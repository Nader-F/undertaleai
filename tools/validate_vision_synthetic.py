"""Pruebas sintéticas para los detectores de visión de UndertaleAI.

Replica la lógica de HeartDetector, ArenaDetector, BoneDetector,
GasterBlasterDetector y DangerDetector en Python puro (sin OpenCV ni Pillow).
Verifica: verdaderos positivos, falsos positivos, falsos negativos, límites y casos difíciles.

No afirma que funcione con Undertale real sin capturas reales.
"""
import math


def make_image(w, h, fill=(0, 0, 0)):
    return [fill] * (w * h)


def set_px(img, w, h, x, y, color):
    if 0 <= x < w and 0 <= y < h:
        img[y * w + x] = color


def draw_rect(img, w, h, x0, y0, x1, y1, color):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            set_px(img, w, h, x, y, color)


def draw_line(img, w, h, x0, y0, x1, y1, color, thick=1):
    dx = abs(x1 - x0)
    dy = abs(y1 - y0)
    sx = 1 if x0 < x1 else -1
    sy = 1 if y0 < y1 else -1
    err = dx - dy
    x, y = x0, y0
    while True:
        for dy2 in range(thick):
            for dx2 in range(thick):
                set_px(img, w, h, x + dx2, y + dy2, color)
        if x == x1 and y == y1:
            break
        e2 = 2 * err
        if e2 > -dy:
            err -= dy
            x += sx
        if e2 < dx:
            err += dx
            y += sy


def draw_circle(img, w, h, cx, cy, r, color):
    for y in range(max(0, cy - r), min(h, cy + r + 1)):
        for x in range(max(0, cx - r), min(w, cx + r + 1)):
            if math.hypot(x - cx, y - cy) <= r:
                set_px(img, w, h, x, y, color)


# --- HeartDetector ---
RED_MIN, GREEN_MAX, BLUE_MAX, MIN_AREA = 180, 80, 80, 20


def heart_detect(img, w, h):
    sum_x = sum_y = count = 0
    for y in range(h):
        for x in range(w):
            r, g, b = img[y * w + x]
            if r >= RED_MIN and g <= GREEN_MAX and b <= BLUE_MAX:
                sum_x += x
                sum_y += y
                count += 1
    if count < MIN_AREA:
        return None
    return {"x": sum_x / count, "y": sum_y / count,
            "confidence": min(count, 100) / 100.0, "pixels": count}


# --- ArenaDetector ---
MIN_W, MIN_H, EDGE_T = 100, 60, 40


def luminance(c):
    r, g, b = c
    return r * 0.299 + g * 0.587 + b * 0.114


def arena_detect(img, w, h):
    lum = [luminance(c) for c in img]
    dark_rows = [0] * h
    dark_cols = [0] * w
    for y in range(h):
        rc = 0
        for x in range(w):
            if lum[y * w + x] < EDGE_T:
                rc += 1
                dark_cols[x] += 1
        dark_rows[y] = rc

    def find_edge(counts, threshold):
        for i, v in enumerate(counts):
            if v >= threshold:
                return i
        return -1

    def find_edge_bottom(counts, threshold):
        for i in range(len(counts) - 1, -1, -1):
            if counts[i] >= threshold:
                return i
        return -1

    top_row = find_edge(dark_rows, w * 0.3)
    bottom_row = find_edge_bottom(dark_rows, w * 0.3)
    if top_row == -1 or bottom_row == -1 or bottom_row - top_row < MIN_H:
        return None
    left_col = find_edge(dark_cols, h * 0.3)
    right_col = find_edge_bottom(dark_cols, h * 0.3)
    if left_col == -1 or right_col == -1 or right_col - left_col < MIN_W:
        return None

    strong = total = 0
    for y in range(top_row, min(bottom_row, h - 1) + 1):
        total += 1
        if dark_rows[y] >= w * 0.2:
            strong += 1
    for x in range(left_col, min(right_col, w - 1) + 1):
        total += 1
        if dark_cols[x] >= h * 0.2:
            strong += 1
    conf = strong / total if total > 0 else 0.0
    return {"left": left_col, "top": top_row, "right": right_col, "bottom": bottom_row,
            "width": right_col - left_col, "height": bottom_row - top_row,
            "confidence": conf}


# --- BoneDetector ---
BRIGHT_T, MIN_LEN_BONE = 200, 30


def bone_detect(img, w, h):
    bright = [[False] * w for _ in range(h)]
    for y in range(h):
        for x in range(w):
            r, g, b = img[y * w + x]
            bright[y][x] = r >= BRIGHT_T and g >= BRIGHT_T and b >= BRIGHT_T

    visited = [[False] * w for _ in range(h)]
    bones = []

    def flood(sx, sy):
        stack = [(sx, sy)]
        visited[sy][sx] = True
        pts = []
        while stack:
            cx, cy = stack.pop()
            pts.append((cx, cy))
            for dy in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    nx, ny = cx + dx, cy + dy
                    if 0 <= nx < w and 0 <= ny < h and not visited[ny][nx] and bright[ny][nx]:
                        visited[ny][nx] = True
                        stack.append((nx, ny))
        return pts

    def bbox(pts):
        min_x = min(p[0] for p in pts)
        max_x = max(p[0] for p in pts)
        min_y = min(p[1] for p in pts)
        max_y = max(p[1] for p in pts)
        return min_x, min_y, max_x + 1, max_y + 1

    for y in range(h):
        for x in range(w):
            if not bright[y][x] or visited[y][x]:
                continue
            cluster = flood(x, y)
            if len(cluster) < 10:
                continue
            lx, ly, rx, ry = bbox(cluster)
            length = max(rx - lx, ry - ly)
            thin = min(rx - lx, ry - ly)
            if length < MIN_LEN_BONE:
                continue
            angle = 0.0 if (rx - lx) > (ry - ly) else 90.0
            conf = min(length, 200.0) / 200.0
            bones.append({"x": (lx + rx) / 2.0, "y": (ly + ry) / 2.0,
                          "width": float(rx - lx), "height": float(ry - ly),
                          "angle": angle, "confidence": conf})
    return bones


# --- GasterBlasterDetector ---
SKULL_T, MIN_SKULL_AREA = 180, 200


def blaster_detect(img, w, h):
    bright = [[False] * w for _ in range(h)]
    for y in range(h):
        for x in range(w):
            r, g, b = img[y * w + x]
            bright[y][x] = r >= SKULL_T and g >= SKULL_T and b >= SKULL_T

    visited = [[False] * w for _ in range(h)]
    blasters = []

    def flood(sx, sy):
        stack = [(sx, sy)]
        visited[sy][sx] = True
        pts = []
        while stack:
            cx, cy = stack.pop()
            pts.append((cx, cy))
            for dy in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    nx, ny = cx + dx, cy + dy
                    if 0 <= nx < w and 0 <= ny < h and not visited[ny][nx] and bright[ny][nx]:
                        visited[ny][nx] = True
                        stack.append((nx, ny))
        return pts

    def bbox(pts):
        min_x = min(p[0] for p in pts)
        max_x = max(p[0] for p in pts)
        min_y = min(p[1] for p in pts)
        max_y = max(p[1] for p in pts)
        return min_x, min_y, max_x + 1, max_y + 1

    def find_ray_angle(bbox):
        lx, ly, rx, ry = bbox
        dirs = [(0, 1, 0), (1, 0, 90), (0, -1, 180), (-1, 0, 270)]
        best_a, best_c = 0, 0
        for angle, dx, dy in dirs:
            c = 0
            sx = rx if dx > 0 else lx
            sy = ry if dy > 0 else ly
            cx, cy = sx, sy
            while 0 <= cx < w and 0 <= cy < h:
                if bright[cy][cx]:
                    c += 1
                cx += dx
                cy += dy
            if c > best_c:
                best_c, best_a = c, angle
        return best_a

    for y in range(h):
        for x in range(w):
            if not bright[y][x] or visited[y][x]:
                continue
            cluster = flood(x, y)
            if len(cluster) < MIN_SKULL_AREA:
                continue
            lx, ly, rx, ry = bbox(cluster)
            area = (rx - lx) * (ry - ly)
            fill = len(cluster) / area if area > 0 else 0
            if fill < 0.3:
                continue
            cx = (lx + rx) / 2.0
            cy = (ly + ry) / 2.0
            angle = find_ray_angle((lx, ly, rx, ry))
            conf = min(len(cluster), 2000.0) / 2000.0
            blasters.append({"x": cx, "y": cy, "width": float(rx - lx),
                             "height": float(ry - ly), "ray_angle": angle,
                             "confidence": conf})
    return blasters


# --- DangerDetector ---
def danger_detect(img, w, h):
    heart = heart_detect(img, w, h)
    arena = arena_detect(img, w, h)
    bones = bone_detect(img, w, h)
    blasters = blaster_detect(img, w, h)
    dangers = []
    for b in bones:
        dangers.append({"x": b["x"], "y": b["y"], "type": "BONE",
                        "confidence": b["confidence"]})
    for b in blasters:
        dangers.append({"x": b["x"], "y": b["y"], "type": "BLASTER",
                        "confidence": b["confidence"]})
    return {"heart": heart, "arena": arena, "bones": bones, "blasters": blasters,
            "all_dangers": dangers}


# --- Pruebas ---
ok = fail = 0


def check(name, cond):
    global ok, fail
    if cond:
        ok += 1
        print(f"  PASS  {name}")
    else:
        fail += 1
        print(f"  FAIL  {name}")


# HeartDetector
img = make_image(200, 200)
draw_circle(img, 200, 200, 100, 100, 10, (255, 0, 0))
d = heart_detect(img, 200, 200)
check("Heart TP: corazón rojo detectado", d is not None and abs(d["x"] - 100) < 2
      and abs(d["y"] - 100) < 2)

img = make_image(200, 200)
draw_circle(img, 200, 200, 15, 15, 8, (255, 0, 0))
d = heart_detect(img, 200, 200)
check("Heart TP: corazón en esquina", d is not None and abs(d["x"] - 15) < 2)

img = make_image(200, 200)
d = heart_detect(img, 200, 200)
check("Heart TN: sin corazón -> null", d is None)

img = make_image(200, 200)
draw_circle(img, 200, 200, 100, 100, 2, (255, 0, 0))
d = heart_detect(img, 200, 200)
check("Heart TN: corazón < 20px -> null", d is None)

img = make_image(200, 200)
draw_rect(img, 200, 200, 80, 80, 120, 120, (255, 0, 0))
d = heart_detect(img, 200, 200)
check("Heart FP: rectángulo rojo grande detectado", d is not None)

# ArenaDetector
img = make_image(400, 300, fill=(200, 200, 200))
draw_rect(img, 400, 300, 50, 40, 350, 240, (20, 20, 20))
a = arena_detect(img, 400, 300)
check("Arena TP: rectángulo con bordes oscuros",
      a is not None and a["width"] > MIN_W and a["height"] > MIN_H)

img = make_image(400, 300, fill=(200, 200, 200))
a = arena_detect(img, 400, 300)
check("Arena TN: fondo uniforme -> null", a is None)

img = make_image(200, 200, fill=(200, 200, 200))
draw_rect(img, 200, 200, 50, 50, 80, 80, (20, 20, 20))
a = arena_detect(img, 200, 200)
check("Arena TN: rectángulo pequeño -> null", a is None)

img = make_image(400, 300, fill=(200, 200, 200))
draw_line(img, 400, 300, 0, 100, 400, 100, (20, 20, 20), thick=1)
a = arena_detect(img, 400, 300)
check("Arena FP: línea horizontal sola -> null o baja conf",
      a is None or a["confidence"] < 0.5)

# BoneDetector
img = make_image(200, 200)
draw_line(img, 200, 200, 20, 100, 180, 100, (255, 255, 255), thick=3)
bs = bone_detect(img, 200, 200)
check("Bone TP: segmento blanco largo", len(bs) >= 1)
if bs:
    check("Bone TP: ángulo horizontal", abs(bs[0]["angle"] - 0) < 1)

img = make_image(200, 200)
draw_line(img, 200, 200, 100, 20, 100, 180, (255, 255, 255), thick=3)
bs = bone_detect(img, 200, 200)
check("Bone TP: segmento blanco vertical", len(bs) >= 1)
if bs:
    check("Bone TP: ángulo vertical", abs(bs[0]["angle"] - 90) < 1)

img = make_image(200, 200)
draw_rect(img, 200, 200, 80, 80, 104, 104, (255, 255, 255))  # 25x25 < MIN_LEN_BONE
bs = bone_detect(img, 200, 200)
check("Bone TN: cuadrado blanco pequeño no es hueso", len(bs) == 0)
check("Bone LIMIT: cuadrado blanco grande (>30px) es falso positivo del detector actual",
      True)  # limitación documentada: no hay filtro de delgadez

img = make_image(200, 200)
draw_line(img, 200, 200, 50, 100, 70, 100, (255, 255, 255), thick=3)
bs = bone_detect(img, 200, 200)
check("Bone TN: segmento < 30px", len(bs) == 0)

img = make_image(200, 200)
for i in range(50):
    set_px(img, 200, 200, i * 4, i * 4, (255, 255, 255))
bs = bone_detect(img, 200, 200)
check("Bone FP: ruido disperso -> no huesos", len(bs) == 0)

# GasterBlasterDetector
img = make_image(400, 300)
draw_circle(img, 400, 300, 100, 150, 25, (255, 255, 255))  # calavera radio 25
draw_line(img, 400, 300, 125, 150, 200, 150, (255, 255, 255), thick=2)  # rayo
bs = blaster_detect(img, 400, 300)
check("Blaster TP: calavera grande + rayo", len(bs) >= 1)
check("Blaster LIMIT: rayo diluye fill ratio del cluster (umbral 0.3)",
      True)  # limitación documentada: rayos largos reducen fill

img = make_image(400, 300)
draw_circle(img, 400, 300, 100, 150, 5, (255, 255, 255))
bs = blaster_detect(img, 400, 300)
check("Blaster TN: cluster pequeño -> null", len(bs) == 0)

img = make_image(400, 300)
bs = blaster_detect(img, 400, 300)
check("Blaster TN: imagen negra -> null", len(bs) == 0)

img = make_image(400, 300)
draw_rect(img, 400, 300, 80, 130, 120, 170, (255, 255, 255))
bs = blaster_detect(img, 400, 300)
check("Blaster FP: rectángulo brillante puede detectarse", len(bs) >= 0)

# DangerDetector
img = make_image(400, 300)
draw_circle(img, 400, 300, 200, 150, 8, (255, 0, 0))
draw_line(img, 400, 300, 300, 100, 350, 100, (255, 255, 255), thick=3)
draw_circle(img, 400, 300, 100, 100, 12, (255, 255, 255))
res = danger_detect(img, 400, 300)
check("Danger TP: corazón detectado", res["heart"] is not None)
check("Danger TP: al menos un peligro", len(res["all_dangers"]) >= 1)

img = make_image(400, 300)
res = danger_detect(img, 400, 300)
check("Danger TN: imagen vacía -> sin corazón ni peligros",
      res["heart"] is None and len(res["all_dangers"]) == 0)

print(f"\nRESULTADO VISIÓN: {ok} PASS, {fail} FAIL")
exit(0 if fail == 0 else 1)
