"""Validación sintética completa de Fase 3 (UndertaleAI).

Cubre:
- ObjectTracker: asociación, IDs estables, limpieza de objetos perdidos
- HeartModeDetector: clasificación por color, transiciones de modo, gravedad
- CollisionPredictor mejorado: objetos rastreados con velocidad, gravedad, zonas seguras
- DeterministicController mejorado: conciencia de modos del corazón

Replica la lógica Kotlin en Python puro. No afirma que funcione con Undertale real.
"""
import math
import time

# ============================================================
# ObjectTracker (replica de Kotlin)
# ============================================================

HEART_RADIUS = 6.0
HAZARD_RADIUS = 6.0
HORIZON_FRAMES = 60


class TrackedObject:
    def __init__(self, id, obj_type, x, y, prev_x=None, prev_y=None,
                 vx=0.0, vy=0.0, size=10.0, confidence=1.0,
                 frames_missing=0, frames_seen=1):
        self.id = id
        self.type = obj_type  # "bone", "blaster", "other"
        self.x = x
        self.y = y
        self.prev_x = prev_x
        self.prev_y = prev_y
        self.vx = vx
        self.vy = vy
        self.size = size
        self.confidence = confidence
        self.frames_missing = frames_missing
        self.frames_seen = frames_seen

    def distance_to(self, px, py):
        return math.hypot(self.x - px, self.y - py)

    def is_active(self, max_missing):
        return self.frames_missing <= max_missing


class ObjectTracker:
    def __init__(self, association_distance=40.0, max_missing_frames=5):
        self.association_distance = association_distance
        self.max_missing_frames = max_missing_frames
        self.next_id = 0
        self.tracked = {}  # id -> TrackedObject

    @property
    def active_objects(self):
        return [o for o in self.tracked.values() if o.is_active(self.max_missing_frames)]

    @property
    def count(self):
        return len(self.active_objects)

    def update(self, dangers):
        """dangeres: lista de (x, y, type, confidence)"""
        remaining = list(dangers)
        updated = {}

        # 1. Asociar cada detección con el objeto existente más cercano del mismo tipo
        for dx, y, dtype, conf in remaining:
            best_match = None
            best_dist = float('inf')
            for obj in self.tracked.values():
                if obj.type != dtype or not obj.is_active(self.max_missing_frames):
                    continue
                dist = obj.distance_to(dx, y)
                if dist < best_dist:
                    best_dist = dist
                    best_match = obj

            if best_match is not None and best_dist <= self.association_distance:
                vx = (dx - best_match.prev_x) if best_match.prev_x is not None else 0.0
                vy = (y - best_match.prev_y) if best_match.prev_y is not None else 0.0
                smoothed_vx = best_match.vx * 0.7 + vx * 0.3
                smoothed_vy = best_match.vy * 0.7 + vy * 0.3
                updated[best_match.id] = TrackedObject(
                    id=best_match.id, obj_type=dtype, x=dx, y=y,
                    prev_x=best_match.x, prev_y=best_match.y,
                    vx=smoothed_vx, vy=smoothed_vy,
                    size=best_match.size * 0.5 + conf * 20 * 0.5,
                    confidence=conf, frames_missing=0,
                    frames_seen=best_match.frames_seen + 1
                )
            else:
                new_id = self.next_id
                self.next_id += 1
                updated[new_id] = TrackedObject(
                    id=new_id, obj_type=dtype, x=dx, y=y,
                    prev_x=None, prev_y=None, vx=0.0, vy=0.0,
                    size=conf * 20, confidence=conf,
                    frames_missing=0, frames_seen=1
                )

        # 2. Incrementar framesMissing para objetos no actualizados
        for oid, obj in self.tracked.items():
            if oid not in updated:
                if obj.frames_missing < self.max_missing_frames:
                    updated[oid] = TrackedObject(
                        id=obj.id, obj_type=obj.type, x=obj.x, y=obj.y,
                        prev_x=obj.prev_x, prev_y=obj.prev_y,
                        vx=obj.vx, vy=obj.vy, size=obj.size,
                        confidence=obj.confidence * 0.8,
                        frames_missing=obj.frames_missing + 1,
                        frames_seen=obj.frames_seen
                    )
                # si supera max_missing_frames, se elimina

        self.tracked = updated

    def get_active_dangers(self):
        return [(o.x, o.y, o.type, o.confidence) for o in self.active_objects]


# ============================================================
# HeartModeDetector (replica de Kotlin)
# ============================================================

class HeartMode:
    NORMAL = "normal"
    ALTERNATIVE = "alternative"
    GRAVITY_DOWN = "gravity_down"
    GRAVITY_RIGHT = "gravity_right"
    GRAVITY_UP = "gravity_up"
    GRAVITY_LEFT = "gravity_left"
    UNKNOWN = "unknown"


class HeartModeDetection:
    def __init__(self, mode, confidence, color, x, y, frames_in_mode):
        self.mode = mode
        self.confidence = confidence
        self.color = color
        self.x = x
        self.y = y
        self.frames_in_mode = frames_in_mode


class HeartModeDetector:
    def __init__(self):
        self.current_mode = HeartMode.UNKNOWN
        self.frames_in_mode = 0
        self.last_x = None
        self.last_y = None
        self.last_vy = 0.0
        self.current_confidence = 0.0

    def detect(self, detection, arena=None):
        """detection: (x, y, confidence, pixels, color) or None.
        color: "red", "blue", "white", or None (inferred from confidence if None)"""
        if detection is None:
            self.frames_in_mode += 1
            return HeartModeDetection(
                self.current_mode,
                max(0.0, self.current_confidence * 0.9),
                "unknown", self.last_x or 0, self.last_y or 0,
                self.frames_in_mode
            )

        x, y, conf, pixels, color = detection
        if color is None:
            color = self._classify_color(conf)

        vy = 0.0
        if self.last_y is not None:
            vy = y - self.last_y
        self.last_x = x
        self.last_y = y
        self.last_vy = self.last_vy * 0.7 + vy * 0.3

        if color == "red":
            if self.last_vy > 2.0 and arena and y > arena[1] + arena[3] * 0.6:
                new_mode, conf = HeartMode.GRAVITY_DOWN, 0.6
            else:
                new_mode, conf = HeartMode.NORMAL, 0.9
        elif color == "blue":
            new_mode, conf = HeartMode.GRAVITY_DOWN, 0.95
        elif color == "white":
            new_mode, conf = HeartMode.NORMAL, 0.7
        else:
            new_mode, conf = HeartMode.UNKNOWN, 0.3

        if new_mode != self.current_mode:
            self.current_mode = new_mode
            self.frames_in_mode = 1
        else:
            self.frames_in_mode += 1

        self.current_confidence = conf
        return HeartModeDetection(new_mode, conf, color, x, y, self.frames_in_mode)

    def _classify_color(self, conf):
        if conf > 0.7:
            return "red"
        elif conf > 0.4:
            return "blue"
        else:
            return "white"

    def reset(self):
        self.current_mode = HeartMode.UNKNOWN
        self.frames_in_mode = 0
        self.last_x = None
        self.last_y = None
        self.last_vy = 0.0
        self.current_confidence = 0.0


# ============================================================
# CollisionPredictor mejorado (replica de Kotlin)
# ============================================================

def predict(dx, dy, vx, vy, hx, hy, hvx=0.0, hvy=0.0):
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
    urgency = (1.0 - impact / HORIZON_FRAMES) if impact is not None else min(min_dist, 200.0) / 200.0
    return {'frames_to_impact': impact, 'min_distance': min_dist, 'urgency': urgency}


def threats_from_tracked(tracked_objects, hx, hy, hvx=0.0, hvy=0.0):
    threats = []
    for obj in tracked_objects:
        t = predict(obj.x, obj.y, obj.vx, obj.vy, hx, hy, hvx, hvy)
        t['type'] = obj.type
        threats.append(t)
    threats = [t for t in threats if t['frames_to_impact'] is not None]
    threats.sort(key=lambda x: -x['urgency'])
    return threats


def danger_at(x, y, dangers):
    danger = 0.0
    for d in dangers:
        d2 = math.hypot(d[0] - x, d[1] - y)
        # d puede ser (x, y, confidence) o (x, y, type, confidence)
        conf = d[2] if len(d) == 3 else d[3]
        danger += 1000.0 * conf if d2 < 1 else (100.0 / (d2 + 1.0)) * conf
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
            zones.append({'x': cx, 'y': cy, 'danger': danger_at(cx, cy, dangers)})
    zones.sort(key=lambda z: z['danger'])
    return zones


# ============================================================
# DeterministicController mejorado (replica de Kotlin)
# ============================================================

class Direction:
    NONE = "NONE"
    UP = "UP"
    DOWN = "DOWN"
    LEFT = "LEFT"
    RIGHT = "RIGHT"


DEFAULT_STEP = 8.0
GRAVITY_STEP = 6.0


def decide(hx, hy, dangers, border=None, mode=HeartMode.NORMAL,
           safe_zones_list=None, hvx=0.0, hvy=0.0):
    step = GRAVITY_STEP if mode in (HeartMode.GRAVITY_DOWN, HeartMode.GRAVITY_UP,
                                    HeartMode.GRAVITY_LEFT, HeartMode.GRAVITY_RIGHT) else DEFAULT_STEP

    current = danger_at(hx, hy, dangers)
    best_dir = Direction.NONE
    best_danger = current
    best_reason = "quieto"

    candidates = [
        (Direction.UP, hx, hy - step),
        (Direction.DOWN, hx, hy + step),
        (Direction.LEFT, hx - step, hy),
        (Direction.RIGHT, hx + step, hy),
    ]

    for dir_name, nx, ny in candidates:
        if border and len(border) >= 4:
            if nx < border[0] or nx > border[1] or ny < border[2] or ny > border[3]:
                continue

        # En modo gravedad, el corazón sigue moviéndose en dirección de gravedad
        eval_x = nx
        eval_y = ny
        if mode == HeartMode.GRAVITY_RIGHT:
            eval_x += step
        elif mode == HeartMode.GRAVITY_LEFT:
            eval_x -= step
        if mode == HeartMode.GRAVITY_DOWN:
            eval_y += step
        elif mode == HeartMode.GRAVITY_UP:
            eval_y -= step

        d = danger_at(eval_x, eval_y, dangers)

        safe_bonus = 0.0
        if safe_zones_list:
            min_zone = min(zones, key=lambda z: z['danger']) if zones else None
            if min_zone and d <= min_zone['danger'] * 1.5:
                safe_bonus = -5.0

        adjusted = d + safe_bonus
        if adjusted < best_danger:
            best_dir = dir_name
            best_danger = adjusted
            best_reason = f"esquivar (modo={mode})"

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


# --- ObjectTracker ---
print("=== ObjectTracker ===")

# TP: Asociación de detección con objeto existente (ID estable)
tracker = ObjectTracker(association_distance=40.0, max_missing_frames=5)
tracker.update([(100, 100, "bone", 1.0)])
obj_id = tracker.active_objects[0].id
check("Tracker: objeto creado con ID", obj_id is not None)
check("Tracker: objeto activo", tracker.count == 1)

# Segunda actualización: misma posición -> mismo ID
tracker.update([(102, 102, "bone", 1.0)])
# Tercera actualización: moverse más para generar velocidad no nula
tracker.update([(104, 104, "bone", 1.0)])
active = tracker.active_objects
check("Tracker: mismo ID tras asociación", len(active) == 1 and active[0].id == obj_id)
check("Tracker: velocidad estimada no nula", abs(active[0].vx) > 0 or abs(active[0].vy) > 0)
check("Tracker: frames_seen incrementado", active[0].frames_seen == 3)

# Objeto perdido temporalmente (no aparece en siguiente frame)
tracker.update([])  # sin detecciones
check("Tracker: objeto aún activo tras 1 frame perdido", tracker.count == 1)
check("Tracker: framesMissing incrementado", tracker.active_objects[0].frames_missing == 1)

# Objeto perdido demasiado tiempo (max_missing_frames=5)
for _ in range(5):
    tracker.update([])
check("Tracker: objeto eliminado tras max_missing_frames", tracker.count == 0)

# Detecciones de diferentes tipos no se confunden
tracker.update([(100, 100, "bone", 1.0), (200, 200, "blaster", 1.0)])
check("Tracker: dos tipos diferentes", tracker.count == 2)
# Blaster cerca del bone pero lejos del blaster existente -> nuevo objeto blaster
tracker.update([(102, 102, "blaster", 1.0)])
check("Tracker: tipos no se confunden (3 objetos: 1 bone + 2 blasters)", tracker.count == 3)

# --- HeartModeDetector ---
print("=== HeartModeDetector ===")

mode_det = HeartModeDetector()

# Corazón rojo normal
det = mode_det.detect((400, 300, 0.9, 50, "red"))
check("Mode: corazón rojo -> NORMAL", det.mode == HeartMode.NORMAL)
check("Mode: color rojo detectado", det.color == "red")

# Corazón azul -> gravedad
det = mode_det.detect((400, 300, 0.95, 50, "blue"))
check("Mode: corazón azul -> GRAVITY_DOWN", det.mode == HeartMode.GRAVITY_DOWN)
check("Mode: color azul detectado", det.color == "blue")

# Transición de modo
det = mode_det.detect((400, 300, 0.9, 50, "red"))
check("Mode: transición registrada", det.frames_in_mode >= 1)
check("Mode: modo ahora es NORMAL tras transición", det.mode == HeartMode.NORMAL)

# Sin detección -> modo se mantiene (NORMAL) pero degrade
det = mode_det.detect(None)
check("Mode: sin detección mantiene modo", det.mode == HeartMode.NORMAL)

mode_det.reset()

# --- CollisionPredictor mejorado ---
print("=== CollisionPredictor ===")

# Peligro estático cercano
threats = threats_from_tracked(
    [TrackedObject(0, "bone", 401, 300, None, None, 0, 0, 10, 1.0, 0, 1)],
    400, 300
)
check("Predictor: colisión cercana detectada", len(threats) >= 1)
if threats:
    check("Predictor: frames_to_impact = 0 para colisión directa", threats[0]['frames_to_impact'] == 0)

# Peligro lejano (sin impacto en horizonte)
threats = threats_from_tracked(
    [TrackedObject(0, "bone", 700, 300, None, None, 0, 0, 10, 1.0, 0, 1)],
    100, 300
)
check("Predictor: peligro lejano sin impacto", len(threats) == 0)

# Peligro con velocidad hacia el corazón (moviéndose izquierda desde x=350)
threats = threats_from_tracked(
    [TrackedObject(0, "bone", 350, 300, None, None, -2, 0, 10, 1.0, 0, 1)],
    300, 300
)
check("Predictor: peligro con vx hacia corazón detectado", len(threats) >= 1)

# Zonas seguras
zones = safe_zones(0, 0, 800, 600, 400, 300, [])
check("Predictor: zonas seguras generadas", len(zones) > 0)
check("Predictor: ordenadas por peligro", all(
    zones[i]['danger'] <= zones[i + 1]['danger'] for i in range(len(zones) - 1)
))

# --- DeterministicController mejorado ---
print("=== DeterministicController ===")

# Sin peligros -> NONE
d = decide(400, 300, [], border=[0, 0, 800, 600], mode=HeartMode.NORMAL)
check("Controller: sin peligros -> NONE", d['direction'] == Direction.NONE)

# Peligro a la derecha, modo normal -> no sugiere RIGHT
d = decide(400, 300, [(410, 300, "bone", 1.0)], border=[0, 0, 800, 600], mode=HeartMode.NORMAL)
check("Controller: no sugiere RIGHT hacia peligro", d['direction'] != Direction.RIGHT)

# Modo gravedad hacia abajo: el corazón cae, no sugiere DOWN (empeoraría)
d = decide(400, 300, [(400, 310, "bone", 1.0)], border=[0, 0, 800, 600],
           mode=HeartMode.GRAVITY_DOWN)
check("Controller: modo gravedad no sugiere DOWN", d['direction'] != Direction.DOWN)

# Respeta bordes de arena
d = decide(10, 10, [(5, 5, "bone", 1.0)], border=[0, 0, 800, 600], mode=HeartMode.NORMAL)
check("Controller: no sugiere fuera de arena por izquierda", d['direction'] != Direction.LEFT)
check("Controller: no sugiere fuera de arena por arriba", d['direction'] != Direction.UP)

# Con zona segura disponible
zones = [{'x': 200, 'y': 300, 'danger': 1.0}]
d = decide(400, 300, [(700, 300, "bone", 1.0)], border=[0, 0, 800, 600],
           mode=HeartMode.NORMAL, safe_zones_list=zones)
check("Controller: con zona segura, no sugiere hacia peligro", d['direction'] != Direction.RIGHT)

# --- Integración completa (pipeline simplificado) ---
print("=== Integración ===")

# Simular un frame completo: corazón + peligro + tracker + decisión
tracker = ObjectTracker()
mode_det = HeartModeDetector()

# Frame 1: corazón rojo, peligro a la derecha
heart = (400, 300, 0.9, 50, "red")
mode_det.detect(heart)
tracker.update([(410, 300, "bone", 1.0)])
d = decide(400, 300, [(410, 300, "bone", 1.0)], border=[0, 0, 800, 600],
           mode=mode_det.current_mode)
check("Integración: peligro a derecha -> no RIGHT", d['direction'] != Direction.RIGHT)

# Frame 2: peligro se mueve, tracker lo sigue
tracker.update([(415, 300, "bone", 1.0)])
# Tercera actualización para generar velocidad no nula
tracker.update([(420, 300, "bone", 1.0)])
check("Integración: tracker sigue peligro", tracker.active_objects[0].vx > 0)

# Frame 3: corazón cambia a azul (gravedad)
mode_det.detect((400, 300, 0.95, 50, "blue"))
check("Integración: modo cambió a GRAVITY_DOWN", mode_det.current_mode == HeartMode.GRAVITY_DOWN)

# En modo gravedad, no sugerir movimiento que acelere la caída
d = decide(400, 300, [(400, 305, "bone", 1.0)], border=[0, 0, 800, 600],
           mode=HeartMode.GRAVITY_DOWN)
check("Integración: gravedad no sugiere DOWN", d['direction'] != Direction.DOWN)

print(f"\nRESULTADO FASE 3: {ok} PASS, {fail} FAIL")
exit(0 if fail == 0 else 1)
