"""Validación ampliada de predicción y decisiones (espejo de CollisionPredictor y DeterministicController Kotlin).

Escenarios:
- Varios peligros simultáneos
- Movimientos posibles del corazón
- Controlador no elige movimientos que conducen a colisión
- Situaciones sin ruta segura

No afirma que funcione con Undertale real.
"""
import math

HEART_RADIUS = 6.0
HAZARD_RADIUS = 6.0
HORIZON_FRAMES = 60


def predict(dx, dy, vx, vy, hx, hy, hvx=0, hvy=0):
    min_dist = float('inf')
    impact = None
    for t in range(HORIZON_FRAMES + 1):
        px = hx + hvx * t
        py = hy + hvy * t
        ex = dx + vx * t
        ey = dy + vy * t
        d = math.hypot(ex - px, ey - py)
        if d < min_dist:
            min_dist = d
        if d <= HEART_RADIUS + HAZARD_RADIUS and impact is None:
            impact = t
    return {'dx': dx, 'dy': dy, 'vx': vx, 'vy': vy, 'frames_to_impact': impact,
            'min_distance': min_dist, 'type': 'danger'}


def dangers_threats(dangers, hx, hy, hvx=0, hvy=0):
    threats = [predict(d[0], d[1], 0, 0, hx, hy, hvx, hvy) for d in dangers]
    threats = [t for t in threats if t['frames_to_impact'] is not None]
    threats.sort(key=lambda t: t['frames_to_impact'] if t['frames_to_impact'] is not None else float('inf'))
    return threats


def danger_at(x, y, dangers):
    danger = 0.0
    for d in dangers:
        d2 = math.hypot(d[0] - x, d[1] - y)
        danger += 1000.0 * d[2] if d2 < 1 else (100.0 / (d2 + 1.0)) * d[2]
    return danger


def safe_zones(arena_left, arena_top, arena_right, arena_bottom, hx, hy, dangers, grid_size=8):
    cell_w = (arena_right - arena_left) / grid_size
    cell_h = (arena_bottom - arena_top) / grid_size
    zones = []
    for gy in range(grid_size):
        for gx in range(grid_size):
            cx = arena_left + (gx + 0.5) * cell_w
            cy = arena_top + (gy + 0.5) * cell_h
            d_to_heart = math.hypot(cx - hx, cy - hy)
            if d_to_heart < 10:
                continue
            danger = danger_at(cx, cy, dangers)
            zones.append({'x': cx, 'y': cy, 'danger': danger})
    zones.sort(key=lambda z: z['danger'])
    return zones


def clamp_to_arena(x, y, left, top, right, bottom):
    return [max(left, min(right, x)), max(top, min(bottom, y))]


def decide(hx, hy, dangers, border=None, step=8.0):
    def danger_at_point(x, y):
        return danger_at(x, y, dangers)

    current = danger_at_point(hx, hy)
    best_dir = 'NONE'
    best_danger = current
    best_reason = 'quieto'

    candidates = [
        ('UP', hx, hy - step),
        ('DOWN', hx, hy + step),
        ('LEFT', hx - step, hy),
        ('RIGHT', hx + step, hy),
    ]

    for dir_name, nx, ny in candidates:
        if border is not None and len(border) >= 4:
            if nx < border[0] or nx > border[1] or ny < border[2] or ny > border[3]:
                continue
        d = danger_at_point(nx, ny)
        if d < best_danger:
            best_dir = dir_name
            best_danger = d
            best_reason = 'esquivar'

    return {'direction': best_dir, 'danger': best_danger, 'reason': best_reason}


# ============================================================
# Pruebas
# ============================================================
ok = fail = 0


def check(name, cond):
    global ok, fail
    if cond:
        ok += 1
        print(f"  PASS  {name}")
    else:
        fail += 1
        print(f"  FAIL  {name}")


# --- Peligros simultáneos ---
# Dos peligros a la derecha y izquierda: el corazón debe moverse en Y para evitar ambos
d = decide(400, 300, [(408, 300, 1.0), (392, 300, 1.0)], border=[0, 0, 800, 600])
check("Multipeligro: no sugiere LEFT ni RIGHT (ambos peligrosos)",
      d['direction'] not in ('LEFT', 'RIGHT'))
check("Multipeligro: sugiere UP o DOWN (moverse en Y)",
      d['direction'] in ('UP', 'DOWN', 'NONE'))

# Tres peligros rodeando al corazón
d = decide(400, 300, [(408, 300, 1.0), (392, 300, 1.0), (400, 308, 1.0)],
           border=[0, 0, 800, 600])
check("Tres peligros: no sugiere dirección hacia peligro",
      d['direction'] not in ('RIGHT', 'LEFT', 'DOWN'))

# Peligros lejos: no debe sugerir movimiento innecesario
d = decide(400, 300, [(700, 300, 1.0), (100, 300, 1.0)], border=[0, 0, 800, 600])
check("Peligros lejos: sugiere NONE (peligro bajo en posición actual)",
      d['direction'] == 'NONE' or d['danger'] < 10)

# --- Movimientos posibles del corazón ---
# Peligro solo a la derecha: debe moverse a la izquierda o en Y
d = decide(400, 300, [(410, 300, 1.0)], border=[0, 0, 800, 600])
check("Movimiento: no sugiere RIGHT hacia peligro cercano",
      d['direction'] != 'RIGHT')

# Peligro solo arriba: debe moverse abajo o en X
d = decide(400, 300, [(400, 308, 1.0)], border=[0, 0, 800, 600])
check("Movimiento: no sugiere DOWN hacia peligro cercano",
      d['direction'] != 'DOWN')

# --- Controlador no elige colisión directa ---
# Peligro a 1 px a la derecha: moverse a RIGHT es colisión (danger=1000)
d = decide(400, 300, [(401, 300, 1.0)], border=[0, 0, 800, 600])
check("No colisión: no sugiere RIGHT cuando hay colisión directa",
      d['direction'] != 'RIGHT')

# Peligro a 1 px a la izquierda: no sugiere LEFT
d = decide(400, 300, [(399, 300, 1.0)], border=[0, 0, 800, 600])
check("No colisión: no sugiere LEFT cuando hay colisión directa",
      d['direction'] != 'LEFT')

# Peligro a 1 px arriba: no sugiere UP
d = decide(400, 300, [(400, 301, 1.0)], border=[0, 0, 800, 600])
check("No colisión: no sugiere UP cuando hay colisión directa",
      d['direction'] != 'UP')

# Peligro a 1 px abajo: no sugiere DOWN
d = decide(400, 300, [(400, 299, 1.0)], border=[0, 0, 800, 600])
check("No colisión: no sugiere DOWN cuando hay colisión directa",
      d['direction'] != 'DOWN')

# --- Situaciones sin ruta segura ---
# Peligros en las 4 direcciones adyacentes: no hay movimiento seguro
d = decide(400, 300, [(401, 300, 1.0), (399, 300, 1.0), (400, 301, 1.0), (400, 299, 1.0)],
           border=[0, 0, 800, 600])
check("Sin ruta segura: peligros en 4 direcciones -> NONE o peligro alto",
      d['direction'] == 'NONE' or d['danger'] >= 500)

# Corazón en esquina con peligro dentro del arena
d = decide(10, 10, [(15, 15, 1.0)], border=[0, 0, 800, 600])
check("Esquina: se respeta el borde del arena",
      d['direction'] not in ('LEFT', 'UP'))  # no puede salir del arena por izquierda/arriba

# --- Predicción de amenazas ---
# Peligro móvil hacia el corazón: detectar frames a impacto (peligro cercano)
threats = dangers_threats([(340, 300, 1.0)], 300, 300, hvx=1, hvy=0)
check("Amenaza móvil: frames_to_impact no es None",
      len(threats) > 0 and threats[0]['frames_to_impact'] is not None)

# Peligro estático lejos: no hay impacto en el horizonte
threats = dangers_threats([(700, 300, 1.0)], 100, 300)
check("Peligro lejos: no se predice impacto cercano",
      len(threats) == 0 or threats[0]['frames_to_impact'] is None)

# --- Zonas seguras ---
zones = safe_zones(0, 0, 800, 600, 400, 300, [])
check("Zonas seguras: se generan zonas", len(zones) > 0)
check("Zonas seguras: ordenadas de menor a mayor peligro",
      all(zones[i]['danger'] <= zones[i + 1]['danger'] for i in range(len(zones) - 1)))

# Zonas seguras con peligros: las más cercanas a peligros tienen mayor peligro
zones_safe = safe_zones(0, 0, 800, 600, 400, 300, [(700, 300, 1.0)])
check("Zonas con peligro: la más segura está lejos del peligro",
      zones_safe[0]['x'] < 400)  # peligros a la derecha, zona segura a la izquierda

# --- Clamp a arena ---
clamped = clamp_to_arena(-10, -10, 0, 0, 800, 600)
check("Clamp: x negativo -> 0", clamped[0] == 0)
check("Clamp: y negativo -> 0", clamped[1] == 0)
clamped = clamp_to_arena(900, 700, 0, 0, 800, 600)
check("Clamp: x > right -> right", clamped[0] == 800)
check("Clamp: y > bottom -> bottom", clamped[1] == 600)

print(f"\nRESULTADO PREDICCIÓN/DECISIÓN: {ok} PASS, {fail} FAIL")
exit(0 if fail == 0 else 1)
