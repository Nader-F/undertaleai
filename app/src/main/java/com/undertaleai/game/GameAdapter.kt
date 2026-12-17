package com.undertaleai.game

import android.graphics.Bitmap
import com.undertaleai.capture.CaptureFrame

/**
 * Interfaz central para adaptadores de juegos.
 *
 * Cada juego soportado por UndertaleAI implementa esta interfaz para definir:
 *  - Cómo observar el estado del juego
 *  - Cómo identificar al jugador
 *  - Cómo reconocer enemigos y peligros
 *  - Cómo interpretar los objetivos
 *  - Qué controles están disponibles
 *  - Cómo evaluar las acciones
 *  - Cómo guardar el progreso
 *  - Cómo detectar victoria, derrota o cambio de fase
 *
 * El sistema es modular: se pueden añadir nuevos adaptadores sin modificar
 * el código existente. Cada adapter se auto-registra en [GameRegistry].
 */
interface GameAdapter {

    /** Identificador único del juego (ej. "undertale", "mario"). */
    val gameId: String

    /** Nombre legible del juego. */
    val gameName: String

    /** Nombre del paquete Android del juego (para auto-detección). */
    val packageName: String

    /** Modos de juego soportados por este adapter. */
    val supportedModes: Set<GameMode>

    // ==================== OBSERVACIÓN ====================

    /** Crea un observador que lee el estado del juego desde frames de captura. */
    fun createObserver(): GameObserver

    /** Crea un detector de entidades visuales. */
    fun createDetector(): GameDetector

    // ==================== JUGADOR ====================

    /** Crea un rastreador de posición/estado del jugador. */
    fun createPlayerTracker(): PlayerTracker

    // ==================== PELIGROS ====================

    /** Crea un analizador de peligros/enemigos. */
    fun createDangerAnalyzer(): DangerAnalyzer

    // ==================== OBJETIVOS ====================

    /** Crea un evaluador de objetivos y reglas del juego. */
    fun createObjectiveEvaluator(): ObjectiveEvaluator

    // ==================== CONTROLES ====================

    /** Crea un controlador que envía acciones al juego. */
    fun createController(): GameControllerAdapter

    // ==================== PROGRESO ====================

    /** Crea un rastreador de progreso (puntuación, niveles, etc.). */
    fun createProgressTracker(): ProgressTracker

    // ==================== PERFIL INICIAL ====================

    /** Crea un perfil inicial basado en auto-detección del juego. */
    fun createInitialProfile(): GameProfile
}

/** Modos de juego soportados por un adapter. */
enum class GameMode {
    PLAY,      // La IA juega autónomamente
    LEARN,     // La IA observa y aprende del jugador humano
    TRAIN      // La IA practica y mejora mediante experiencia
}

/** Estado observado del juego en un frame dado. */
data class GameObservation(
    val frame: CaptureFrame,
    val playerState: PlayerState?,
    val dangers: List<Danger>,
    val arena: Arena?,
    val heartMode: HeartMode?,
    val timestampNs: Long
)

/** Estado del jugador (corazón, posición, etc.). */
data class PlayerState(
    val x: Float,
    val y: Float,
    val mode: HeartMode?,
    val confidence: Float,
    val hp: Int? = null,
    val maxHp: Int? = null
)

/** Peligro detectado en el juego. */
data class Danger(
    val x: Float,
    val y: Float,
    val type: DangerType,
    val confidence: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val size: Float = 0f
)

/** Tipo de peligro genérico. */
enum class DangerType {
    PROJECTILE,  // Huesos, rayos, etc.
    ENEMY,       // Enemigos activos
    OBSTACLE,    // Obstáculos estáticos
    OTHER
}

/** Área de juego (arena, escenario, etc.). */
data class Arena(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val confidence: Float
)

/** Modo del corazón/jugador (gravedad, normal, etc.). */
enum class HeartMode {
    NORMAL, ALTERNATIVE, GRAVITY_DOWN, GRAVITY_UP, GRAVITY_LEFT, GRAVITY_RIGHT, UNKNOWN
}

/** Resultado de detección de entidades. */
data class DetectionResult(
    val dangers: List<Danger>,
    val player: PlayerState?,
    val arena: Arena?,
    val heartMode: HeartMode?
)

/** Rastreador de posición del jugador. */
interface PlayerTracker {
    fun track(observation: GameObservation): PlayerState?
    fun reset()
}

/** Analizador de peligros. */
interface DangerAnalyzer {
    fun analyze(observation: GameObservation): List<Danger>
    fun reset()
}

/** Evaluador de objetivos y reglas. */
interface ObjectiveEvaluator {
    fun evaluate(state: GameState): ObjectiveResult
    fun isVictory(state: GameState): Boolean
    fun isDefeat(state: GameState): Boolean
    fun isPhaseChange(state: GameState): Boolean
}

/** Estado completo del juego para evaluación. */
data class GameState(
    val player: PlayerState?,
    val dangers: List<Danger>,
    val arena: Arena?,
    val heartMode: HeartMode?,
    val frameNumber: Int,
    val timestampNs: Long
)

/** Resultado de evaluación de objetivos. */
data class ObjectiveResult(
    val isSafe: Boolean,
    val dangerLevel: Float,      // 0 = seguro, 1 = crítico
    val recommendedAction: GameAction?,
    val reason: String
)

/** Acción de control genérica. */
data class GameAction(
    val type: ActionType,
    val x: Float = 0f,
    val y: Float = 0f,
    val durationMs: Long = 100
)

enum class ActionType {
    NONE, UP, DOWN, LEFT, RIGHT, TAP, SWIPE
}

/** Controlador de acciones al juego. */
interface GameControllerAdapter {
    fun execute(action: GameAction): Boolean
    fun calibrate(params: Map<String, Float>)
    fun isAvailable(): Boolean
    fun reset()
}

/** Rastreador de progreso del juego. */
interface ProgressTracker {
    fun update(state: GameState): ProgressEvent?
    fun reset()
}

data class ProgressEvent(
    val type: ProgressEventType,
    val value: Float,
    val description: String
)

enum class ProgressEventType {
    SCORE_CHANGE, LEVEL_CHANGE, LIFE_CHANGE, PHASE_CHANGE, VICTORY, DEFEAT
}

/** Perfil de configuración de un juego. */
data class GameProfile(
    val gameId: String,
    val detectionConfig: DetectionConfig,
    val controlConfig: ControlConfig,
    val objectives: List<Objective>,
    val knownPatterns: List<AttackPattern>
)

data class DetectionConfig(
    val method: DetectionMethod = DetectionMethod.VISION,
    val confidenceThreshold: Float = 0.6f,
    val roiRadius: Int = 120,
    val arenaRecheckInterval: Int = 30
)

enum class DetectionMethod { VISION, UAI_TELEMETRY, HYBRID }

data class ControlConfig(
    val scheme: ControlScheme = ControlScheme.DPAD,
    val dpadCenterX: Float = 540f,
    val dpadCenterY: Float = 1900f,
    val dpadRadius: Float = 120f,
    val gestureDurationMs: Long = 80
)

enum class ControlScheme { DPAD, SWIPE, VIRTUAL_JOYSTICK }

data class Objective(
    val id: String,
    val description: String,
    val type: ObjectiveType,
    val targetValue: Float = 0f
)

enum class ObjectiveType { SURVIVE, REACH, COLLECT, DEFEAT, TIME }

data class AttackPattern(
    val id: String,
    val description: String,
    val dangerTypes: Set<DangerType>,
    val typicalPositions: List<FloatArray>,
    val confidence: Float = 0.5f
)

// ==================== OBSERVADOR Y DETECTOR ====================

interface GameObserver {
    fun observe(frame: CaptureFrame): GameObservation
}

interface GameDetector {
    fun detect(bitmap: Bitmap): DetectionResult
}
