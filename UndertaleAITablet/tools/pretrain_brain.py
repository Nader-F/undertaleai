"""
Offline pre-trainer for UndertaleAITablet's TinyBrain (48 -> 64 -> 48 -> 7).
Generates synthetic Undertale gameplay states across:
  1. Dialogue / cutscenes (Z/X progression)
  2. Battle menu navigation (FIGHT / ACT / ITEM / MERCY)
  3. Bullet-hell dodging (heart inside box + top-3 bullets + repulsion field)
  4. Overworld exploration (doors, savepoints, obstacle avoidance)
Trains with AdamW + Focal BCE and outputs default_undertale_brain.utbrain.
"""
import math
import os
import random
import struct

STATE_DIM = 48
H1_DIM = 64
H2_DIM = 48
ACTION_DIM = 7

ACT_UP, ACT_DOWN, ACT_LEFT, ACT_RIGHT, ACT_Z, ACT_X, ACT_C = range(7)


def clamp(v, lo, hi):
    return lo if v < lo else (hi if v > hi else v)


def generate_dataset(n_samples=4500, seed=42):
    rng = random.Random(seed)
    dataset = []

    for idx in range(n_samples):
        s = [0.0] * STATE_DIM
        a = [0.0] * ACTION_DIM
        scenario = idx % 4

        s[5] = rng.uniform(0.0, 1.0)   # room_id_norm
        s[6] = rng.uniform(0.15, 1.0)  # hp_ratio
        s[13] = rng.uniform(0.05, 0.5) # lv_norm

        if scenario == 0:
            # Dialogue / cutscene
            s[0] = 1.0 if rng.random() < 0.35 else 0.0
            s[1] = 1.0  # in_dialog
            s[2] = 1.0
            if rng.random() < 0.72:
                a[ACT_Z] = 1.0
            elif rng.random() < 0.35:
                a[ACT_X] = 1.0

        elif scenario == 1:
            # Battle menu navigation
            s[0] = 1.0
            s[3] = 1.0  # is_menu_turn
            bmenu = rng.choice([0.0, 1.0, 2.0])
            coord = rng.choice([0.0, 1.0, 2.0, 3.0])
            mercy = 1.0 if rng.random() < 0.35 else rng.uniform(0.0, 0.7)
            s[9] = bmenu / 10.0
            s[10] = coord / 4.0
            s[11] = rng.uniform(0.1, 1.0)
            s[12] = mercy

            if bmenu == 0.0:
                target = 3.0 if mercy >= 0.95 else (2.0 if s[6] < 0.4 else 0.0)
                if coord < target:
                    a[ACT_RIGHT] = 1.0
                elif coord > target:
                    a[ACT_LEFT] = 1.0
                else:
                    a[ACT_Z] = 1.0
            else:
                a[ACT_Z] = 1.0

        elif scenario == 2:
            # Battle bullet-hell dodging
            s[0] = 1.0
            s[4] = 1.0  # is_dodge_turn
            s[8] = rng.uniform(0.1, 1.0)
            hx = rng.uniform(-0.9, 0.9)
            hy = rng.uniform(-0.9, 0.9)
            s[28] = hx
            s[29] = hy
            s[30] = rng.uniform(0.2, 0.45)
            s[31] = rng.uniform(0.2, 0.45)

            bullets = []
            rep_x = 0.0
            rep_y = 0.0
            for _ in range(rng.randint(1, 5)):
                dx = rng.uniform(-130.0, 130.0)
                dy = rng.uniform(-130.0, 130.0)
                vx = rng.uniform(-7.0, 7.0)
                vy = rng.uniform(-7.0, 7.0)
                d2 = dx * dx + dy * dy
                inv = 1600.0 / (d2 + 100.0)
                inv_len = 1.0 / math.sqrt(d2 + 1.0)
                rep_x -= dx * inv_len * inv
                rep_y -= dy * inv_len * inv
                bullets.append((d2, dx, dy, vx, vy))

            bullets.sort(key=lambda t: t[0])
            for k in range(min(3, len(bullets))):
                _, dx, dy, vx, vy = bullets[k]
                base = 32 + k * 4
                s[base + 0] = clamp(dx / 160.0, -1.5, 1.5)
                s[base + 1] = clamp(dy / 160.0, -1.5, 1.5)
                s[base + 2] = clamp(vx / 12.0, -1.5, 1.5)
                s[base + 3] = clamp(vy / 12.0, -1.5, 1.5)

            rep_x = clamp(rep_x, -1.5, 1.5)
            rep_y = clamp(rep_y, -1.5, 1.5)
            s[44] = rep_x
            s[45] = rep_y

            _, bdx, bdy, bvx, bvy = bullets[0]
            fut_x = bdx + bvx * 3.0
            fut_y = bdy + bvy * 3.0
            d2 = fut_x * fut_x + fut_y * fut_y
            move_x = rep_x * 1.4 - hx * 0.32
            move_y = rep_y * 1.4 - hy * 0.32
            if 1.0 < d2 < 4500.0:
                inv_d = 1.0 / math.sqrt(d2)
                move_x -= (fut_x * inv_d) * 0.9
                move_y -= (fut_y * inv_d) * 0.9

            if move_x < -0.18:
                a[ACT_LEFT] = 1.0
            elif move_x > 0.18:
                a[ACT_RIGHT] = 1.0
            if move_y < -0.18:
                a[ACT_UP] = 1.0
            elif move_y > 0.18:
                a[ACT_DOWN] = 1.0

        else:
            # Overworld exploration & savepoint interaction
            s[14] = rng.uniform(-0.4, 0.4)
            s[15] = rng.uniform(-0.4, 0.4)
            door_dx = rng.uniform(-1.0, 1.0)
            door_dy = rng.uniform(-1.0, 1.0)
            s[18], s[19], s[20] = door_dx, door_dy, 1.0

            has_inter = rng.random() < 0.5
            if has_inter:
                idx_dx = rng.uniform(-0.45, 0.45)
                idx_dy = rng.uniform(-0.45, 0.45)
                s[21], s[22], s[23] = idx_dx, idx_dy, 1.0
                gx, gy = idx_dx, idx_dy
                if math.hypot(idx_dx, idx_dy) < 0.12:
                    a[ACT_Z] = 1.0
            else:
                gx, gy = door_dx, door_dy

            blk = [1.0 if rng.random() < 0.18 else 0.0 for _ in range(4)]
            s[24], s[25], s[26], s[27] = blk
            if gx < -0.05 and blk[2] < 0.75:
                a[ACT_LEFT] = 1.0
            elif gx > 0.05 and blk[3] < 0.75:
                a[ACT_RIGHT] = 1.0
            if gy < -0.05 and blk[0] < 0.75:
                a[ACT_UP] = 1.0
            elif gy > 0.05 and blk[1] < 0.75:
                a[ACT_DOWN] = 1.0

        dataset.append((s, a))
    return dataset


def sigmoid(x):
    x = clamp(x, -12.0, 12.0)
    return 1.0 / (1.0 + math.exp(-x))


def train_and_export(out_path):
    rng = random.Random(2026)
    data = generate_dataset(3600, seed=42)

    w1_sz = STATE_DIM * H1_DIM
    w2_sz = H1_DIM * H2_DIM
    w3_sz = H2_DIM * ACTION_DIM
    total = w1_sz + H1_DIM + w2_sz + H2_DIM + w3_sz + ACTION_DIM

    params = [0.0] * total
    s1 = math.sqrt(2.0 / STATE_DIM)
    s2 = math.sqrt(2.0 / H1_DIM)
    s3 = math.sqrt(2.0 / H2_DIM)

    off = 0
    for i in range(w1_sz):
        params[off + i] = rng.uniform(-1.0, 1.0) * s1
    off += w1_sz + H1_DIM
    for i in range(w2_sz):
        params[off + i] = rng.uniform(-1.0, 1.0) * s2
    off += w2_sz + H2_DIM
    for i in range(w3_sz):
        params[off + i] = rng.uniform(-1.0, 1.0) * s3
    off += w3_sz
    for i in range(ACTION_DIM):
        params[off + i] = -1.0

    m = [0.0] * total
    v = [0.0] * total
    t = 0

    b1_off = w1_sz
    w2_off = b1_off + H1_DIM
    b2_off = w2_off + w2_sz
    w3_off = b2_off + H2_DIM
    b3_off = w3_off + w3_sz

    lr = 0.004
    bs = 64
    epochs = 14
    last_loss = 0.0
    last_acc = 0.0

    for ep in range(epochs):
        rng.shuffle(data)
        ep_loss = 0.0
        ep_correct = 0
        ep_bits = 0

        for start in range(0, len(data), bs):
            batch = data[start : start + bs]
            grads = [0.0] * total

            for s, target in batch:
                # Forward
                pre_h1 = [0.0] * H1_DIM
                h1 = [0.0] * H1_DIM
                for j in range(H1_DIM):
                    acc = params[b1_off + j]
                    row = j * STATE_DIM
                    for i in range(STATE_DIM):
                        acc += params[row + i] * s[i]
                    pre_h1[j] = acc
                    h1[j] = acc if acc > 0.0 else 0.05 * acc

                pre_h2 = [0.0] * H2_DIM
                h2 = [0.0] * H2_DIM
                for j in range(H2_DIM):
                    acc = params[b2_off + j]
                    row = w2_off + j * H1_DIM
                    for i in range(H1_DIM):
                        acc += params[row + i] * h1[i]
                    pre_h2[j] = acc
                    h2[j] = acc if acc > 0.0 else 0.05 * acc

                d_logits = [0.0] * ACTION_DIM
                for k in range(ACTION_DIM):
                    acc = params[b3_off + k]
                    row = w3_off + k * H2_DIM
                    for i in range(H2_DIM):
                        acc += params[row + i] * h2[i]
                    p = sigmoid(acc)
                    tgt = target[k]
                    if (p >= 0.5) == (tgt > 0.5):
                        ep_correct += 1
                    ep_bits += 1
                    ep_loss += -(tgt * math.log(p + 1e-6) + (1.0 - tgt) * math.log(1.0 - p + 1e-6))
                    dl = p - tgt
                    d_logits[k] = dl
                    grads[b3_off + k] += dl
                    grow = w3_off + k * H2_DIM
                    for i in range(H2_DIM):
                        grads[grow + i] += dl * h2[i]

                d_h2 = [0.0] * H2_DIM
                for k in range(ACTION_DIM):
                    row = w3_off + k * H2_DIM
                    dl = d_logits[k]
                    for i in range(H2_DIM):
                        d_h2[i] += params[row + i] * dl
                for j in range(H2_DIM):
                    dp = d_h2[j] * (1.0 if pre_h2[j] > 0.0 else 0.05)
                    d_h2[j] = dp
                    grads[b2_off + j] += dp
                    grow = w2_off + j * H1_DIM
                    for i in range(H1_DIM):
                        grads[grow + i] += dp * h1[i]

                d_h1 = [0.0] * H1_DIM
                for j in range(H2_DIM):
                    row = w2_off + j * H1_DIM
                    dh = d_h2[j]
                    for i in range(H1_DIM):
                        d_h1[i] += params[row + i] * dh
                for j in range(H1_DIM):
                    dp = d_h1[j] * (1.0 if pre_h1[j] > 0.0 else 0.05)
                    grads[b1_off + j] += dp
                    grow = j * STATE_DIM
                    for i in range(STATE_DIM):
                        grads[grow + i] += dp * s[i]

            t += 1
            inv_bs = 1.0 / len(batch)
            bc1 = 1.0 - (0.9 ** t)
            bc2 = 1.0 - (0.999 ** t)
            step_lr = lr * math.sqrt(bc2) / bc1
            for i in range(total):
                g = clamp(grads[i] * inv_bs, -5.0, 5.0)
                m[i] = 0.9 * m[i] + 0.1 * g
                v[i] = 0.999 * v[i] + 0.001 * g * g
                upd = m[i] / (math.sqrt(v[i]) + 1e-7)
                params[i] -= step_lr * upd + lr * 1e-4 * params[i]

        last_loss = ep_loss / (len(data) * ACTION_DIM)
        last_acc = ep_correct / ep_bits
        print(f"Epoch {ep+1:02d}/{epochs}: loss={last_loss:.4f} acc={last_acc*100:.2f}%")

    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    header = struct.pack(
        "<4sIIIIIifff",
        b"UTBN",
        1,
        STATE_DIM,
        H1_DIM,
        H2_DIM,
        ACTION_DIM,
        0,       # user trainedSteps starts at 0
        0.48,    # initial priorBlend (blends pretrained NN + Undertale prior)
        last_loss,
        last_acc,
    )
    with open(out_path, "wb") as f:
        f.write(header)
        f.write(struct.pack(f"<{total}f", *params))
    print(f"Saved {out_path} ({os.path.getsize(out_path)} bytes)")


if __name__ == "__main__":
    train_and_export(
        r"C:\Users\laser\.gemini\antigravity\scratch\UndertaleAITablet\app\src\main\assets\default_undertale_brain.utbrain"
    )
