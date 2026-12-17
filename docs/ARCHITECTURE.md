# UndertaleAI — Arquitectura Modular GameAdapter

**Estado: IMPLEMENTADO**

---

## Visión General

UndertaleAI está diseñado como un sistema modular donde cada juego tiene su propio **GameAdapter** que implementa interfaces estándar. Esto permite soportar múltiples juegos sin modificar el código base.

## Diagrama de Arquitectura

```
┌─────────────────────────────────────────────────────────────┐
│                    MainActivity (UI)                        │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │  JUGAR Tab  │  │ APRENDER Tab│  │ ENTRENAR Tab│         │
│  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘         │
└─────────┼────────────────┼────────────────┼────────────────┘
          │                │                │
          ▼                ▼                ▼
┌─────────────────────────────────────────────────────────────┐
│              GameRegistry (Registro de Adapters)            │
│  get("undertale")  →  UndertaleAdapter                      │
│  findByPackage("com.example.game")  →  GameAdapter          │
└─────────┬───────────────────────────────────────────────────┘
          │
    ┌─────┴─────┐
    │           │
    ▼           ▼
┌───────────┐ ┌─────────────────────────────────────────────┐
│ Undertale │ │              GameAdapter (interfaz)         │
│  Adapter  │ │                                             │
│           │ │  gameId, gameName, packageName              │
│  Auto-    │ │  supportedModes                             │
│  registra │ │                                             │
│  en       │ │  createObserver()  → GameObserver           │
│  Registry │ │  createDetector()   → GameDetector          │
│           │ │  createPlayerTracker() → PlayerTracker      │
│           │ │  createDangerAnalyzer() → DangerAnalyzer    │
│           │ │  createObjectiveEvaluator() → ObjectiveEval │
│           │ │  createController() → GameControllerAdapter │
│           │ │  createProgressTracker() → ProgressTracker  │
│           │ │  createInitialProfile() → GameProfile       │
└───────────┘ └─────────────────────────────────────────────┘
    │
    ▼
┌─────────────────────────────────────────────────────────────┐
│  Implementaciones Específicas de Undertale                  │
│                                                             │
│  • UndertaleObserver    → Observa frames de captura         │
│  • UndertaleDetector    → Detecta corazón, arena, peligros  │
│  • HeartPlayerTracker   → Rastrea posición del corazón      │
│  • UndertaleDangerAnalyzer → Analiza huesos y blasters      │
│  • SurvivalObjective    → Evalúa objetivos de supervivencia │
│  • UndertaleControllerAdapter → Envía gestos al juego       │
│  • UndertaleProgressTracker → Rastrea progreso              │
└─────────────────────────────────────────────────────────────┘
```

## Interfaces Centrales

### GameAdapter

Cada adapter implementa:
```kotlin
interface GameAdapter {
    val gameId: String
    val gameName: String
    val packageName: String
    val supportedModes: Set<GameMode>
    
    fun createObserver(): GameObserver
    fun createDetector(): GameDetector
    fun createPlayerTracker(): PlayerTracker
    fun createDangerAnalyzer(): DangerAnalyzer
    fun createObjectiveEvaluator(): ObjectiveEvaluator
    fun createController(): GameControllerAdapter
    fun createProgressTracker(): ProgressTracker
    fun createInitialProfile(): GameProfile
}
```

### GameRegistry

Registro central con auto-registro:
```kotlin
object GameRegistry {
    fun register(adapter: GameAdapter): Boolean
    fun get(gameId: String): GameAdapter?
    fun findByPackage(packageName: String): GameAdapter?
    fun all(): List<GameAdapter>
}
```

## Flujo de Procesamiento por Frame

```
Captura (ScreenCaptureService)
    │
    ▼
Visión (DangerDetector)
    ├── Corazón (HeartDetector + ROI)
    ├── Arena (ArenaDetector + caché)
    ├── Peligros (BoneDetector, BlasterDetector + ROI arena)
    └── Modo corazón (HeartModeDetector)
    │
    ▼
Tracking (ObjectTracker)
    │   IDs estables entre frames
    │   Velocidad estimada
    │
    ▼
Predicción (CollisionPredictor)
    │   Amenazas con framesToImpact
    │   Zonas seguras
    │
    ▼
Decisión (DeterministicController)
    │   Dirección óptima
    │   Nivel de peligro
    │
    ▼
Control (GameController + AccessibilityService)
    │   Gestos táctiles al juego
    │
    ▼
UI (MainScreen)
    │   Overlays en tiempo real
    │   Métricas FPS, latencia
```

## Agregando un Nuevo Juego

1. Crear clase que implemente `GameAdapter`
2. Implementar todas las interfaces internas
3. Llamar `GameRegistry.register(this)` en `init`
4. Crear perfil inicial con `createInitialProfile()`
5. Calibrar en dispositivo real

## Limitaciones Conocidas

| Limitación | Descripción |
|------------|-------------|
| Sin protocolo UAI | No hay acceso a variables internas del juego sin inyección GML |
| Solo visión | Detección basada en píxeles, no en memoria del juego |
| Calibración requerida | Umbrales de visión y control deben ajustarse por juego |
| Sin entrenamiento automático | El agente no modifica su propio código sin pruebas |

---

**Nota:** Esta arquitectura no afirma compatibilidad con juegos no probados. Cada nuevo juego requiere validación en dispositivo real.
