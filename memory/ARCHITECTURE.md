# ARCHITECTURE.md
# Arquitectura del Proyecto UndertaleAI

## Visión General

La aplicación sigue una arquitectura modular por capas inspirada en el pipeline de percepción-decisión-acción:

```
Captura → Telemetría UAI → Visión + Tracking → Predicción → Decisión → Control
```

Cada módulo es independiente y tiene una responsabilidad clara. No hay clases vacías ni implementaciones ficticias.

## Diagrama de Módulos y Relaciones

```
┌─────────────────────────────────────────────────────────────────┐
│                     UI (MainActivity.kt)                        │
│  Modos: JUGAR / APRENDER / ENTRENAR                             │
│  Estado: FPS, latencia, corazón, peligros, eventos              │
└─────────────────────────────────────────────────────────────────┘
                              ▲
                              │
┌─────────────────────────────────────────────────────────────────┐
│                    UndertaleAgent.kt (Orquestador)              │
│  Orquesta: captura → UAI → visión → predicción → decisión → ctrl│
│  Produce: AgentOutput (decisión, peligros, zonas seguras, etc.) │
└─────────────────────────────────────────────────────────────────┘
                              ▲
          ┌───────────────────┼───────────────────┐
          │                   │                   │
┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
│   capture/      │  │   prediction/   │  │     ai/         │
│                 │  │                 │  │                 │
│ ScreenCapture   │  │ CollisionPredict│  │ Deterministic   │
│ Service (MediaP │  │ or              │  │ Controller      │
│ rojection)      │  │                 │  │                 │
│ UaiCaptureProce │  │ • threats()     │  │ • decide()      │
│ sor             │  │ • safeZones()   │  │ • act()         │
│                 │  │ • clampToArena()│  │                 │
│ CaptureFrame    │  │ • predictWithGr │  │ Decision        │
│                 │  │ avity()         │  │ Record          │
└─────────────────┘  └─────────────────┘  └─────────────────┘
          │                   │                   │
          ▼                   ▼                   ▼
┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐
│   vision/       │  │   learning/     │  │   control/      │
│                 │  │                 │  │                 │
│ HeartDetector   │  │ Experience      │  │ GameAccessibili │
│ ArenaDetector   │  │ HumanPlayRecord │  │ tyService       │
│ BoneDetector    │  │ RewardModel     │  │ GameController  │
│ GasterBlasterD  │  │ ReinforcementPre│  │                 │
│ etector         │  │ paration        │  │                 │
│ DangerDetector  │  │                 │  │                 │
│ HeartModeDetect │  │                 │  │                 │
│ VisionUtils     │  │                 │  │                 │
│ tracking/       │  │                 │  │                 │
│ ObjectTracker   │  │                 │  │                 │
└─────────────────┘  └─────────────────┘  └─────────────────┘
          │
          ▼
┌─────────────────┐
│   storage/      │
│                 │
│ JsonStorage     │
│                 │
│ • save/load     │
│   experiences   │
│ • save/load     │
│   sessions      │
│ • save/load     │
│   patterns      │
│ • save/load     │
│   decisions     │
└─────────────────┘
```

## Flujo de Datos (processFrame)

1. **Captura**: `ScreenCaptureService` captura pantalla → `CaptureFrame` (bitmap + timestamp + latencia).
2. **Telemetría UAI**: `UaiCaptureProcessor` decodifica `CaptureFrame` → `UaiPacket` (posición corazón, border, peligros internos) o null si no hay paquete.
3. **Visión + Tracking**: `DangerDetector.detect()` ejecuta todos los detectores:
   - `HeartDetector`: posición del corazón (umbral rojo).
   - `ArenaDetector`: límites de la arena (bordes oscuros).
   - `BoneDetector`: huesos (clusters blancos alargados).
   - `GasterBlasterDetector`: blasters (calavera + rayo).
   - `HeartModeDetector`: modo del corazón (color + movimiento).
   - `ObjectTracker`: asocia detecciones entre frames, estima velocidad, mantiene IDs estables.
   - Resultado: `TrackedDangerFrame` (corazón, modo, arena, trackedDangers, allDangers).
4. **Predicción**: `CollisionPredictor.threats()` usa objetos rastreados (con velocidad) o peligros visuales → `List<Threat>` (ordenados por urgencia).
5. **Zonas Seguras**: `CollisionPredictor.safeZones()` divide la arena en grilla → `List<SafeZone>` (ordenadas por menor peligro).
6. **Decisión**: `DeterministicController.decide()` evalúa 4 direcciones cardinales, respeta bordes, considera modo del corazón y zonas seguras → `Decision` (dirección, peligro, razón).
7. **Control**: `GameController.move()` envía gesto vía `GameAccessibilityService.dispatchGesture()` → Boolean (¿se despachó?).

## Espacio de Estados (ReinforcementPreparation.buildState)

Vector de 12 elementos:
```
[0] hx          - Posición X del corazón
[1] hy          - Posición Y del corazón
[2] hspeed      - Velocidad horizontal
[3] vspeed      - Velocidad vertical
[4] hp          - Vida actual
[5] maxHp       - Vida máxima
[6] km          - Karma
[7] nDangers    - Número de peligros activos
[8] minDangerDist - Distancia al peligro más cercano (-1 si ninguno)
[9] arenaW      - Ancho de la arena
[10] arenaH     - Alto de la arena
[11] frameMod   - Fase del turno normalizada (frame % 100 / 100)
```

## Espacio de Acciones

| ID | Nombre | Descripción |
|---|---|---|
| 0 | NONE | Sin movimiento |
| 1 | UP | Mover arriba |
| 2 | DOWN | Mover abajo |
| 3 | LEFT | Mover izquierda |
| 4 | RIGHT | Mover derecha |

## Persistencia (JsonStorage)

| Archivo | Contenido | Formato |
|---|---|---|
| experiences_*.json | Lista de Experience | JSON con versión 2 |
| session_*.json | Metadatos de sesión (inicio, fin, frames, recompensas, vida) | JSON |
| patterns_*.json | Patrones de ataque reconocidos (patrón → conteo) | JSON |
| decisions_*.json | Registros de decisiones (acción elegida, alternativas, peligro antes/después) | JSON |

## Dependencias entre Módulos

```
UndertaleAgent depende de:
  - UaiCaptureProcessor (capture)
  - DangerDetector (vision)
  - CollisionPredictor (prediction)
  - DeterministicController (ai)
  - GameController (control)
  - ReinforcementPreparation (learning) ← opcional, Fase 4: consulta/registro, no gobierna la decisión

DangerDetector depende de:
  - HeartDetector (vision)
  - ArenaDetector (vision)
  - BoneDetector (vision) → VisionUtils
  - GasterBlasterDetector (vision) → VisionUtils
  - HeartModeDetector (vision)
  - ObjectTracker (vision/tracking)

DeterministicController depende de:
  - CollisionPredictor (prediction)

CollisionPredictor no depende de nada externo (lógica pura)

JsonStorage depende de:
  - Experience (learning)
  - DecisionRecord (learning)
  - AttackPatternRecord (learning) ← Creada en Fase 4 (antes faltaba)

MainActivity depende de:
  - ScreenCaptureService (capture)
  - HeartDetector (vision)
```

## Notas de Arquitectura

- Toda la lógica de visión es pura (Bitmap → datos), sin dependencia de OpenCV.
- El decodificador UAI trabaja sobre arrays ARGB, no requiere Pillow ni OpenCV.
- ObjectTracker mantiene identidad estable entre frames para estimar velocidad.
- ReinforcementPreparation no entrena modelos; solo prepara estructuras y calcula recompensas.
- El protocolo UAI es opcional; la vía principal es visión artificial sobre capturas normales.
- No se compila APK por falta de JDK/SDK/Gradle y espacio limitado.
