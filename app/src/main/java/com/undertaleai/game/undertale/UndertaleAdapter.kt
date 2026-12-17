package com.undertaleai.game.undertale

import android.graphics.Bitmap
import com.undertaleai.capture.CaptureFrame
import com.undertaleai.control.GameController
import com.undertaleai.game.*
import com.undertaleai.prediction.CollisionPredictor
import com.undertaleai.vision.HeartDetector
import com.undertaleai.vision.ArenaDetector
import com.undertaleai.vision.BoneDetector
import com.undertaleai.vision.GasterBlasterDetector
import com.undertaleai.vision.HeartModeDetector
import com.undertaleai.vision.DangerDetector
import com.undertaleai.vision.tracking.ObjectTracker

/**
 * Adapter de Undertale.
 *
 * Envuelve el código específico de Undertale existente (Fases 1-5) bajo la
 * interfaz [GameAdapter], permitiendo que el sistema funcione con otros juegos
 * en el futuro sin modificar este código.
 *
 * Este adapter se auto-registra en [GameRegistry] al inicializarse.
 */
class UndertaleAdapter : GameAdapter {

    override val gameId = "undertale"
    override val gameName = "Undertale"
    override val packageName = "com.companyname.empty"
    override val supportedModes = setOf(GameMode.PLAY, GameMode.LEARN, GameMode.TRAIN)

    private val heartDetector = HeartDetector()
    private val arenaDetector = ArenaDetector()
    private val boneDetector = BoneDetector()
    private val blasterDetector = GasterBlasterDetector()
    private val modeDetector = HeartModeDetector()
    private val tracker = ObjectTracker()
    private val dangerDetector = DangerDetector(
        heartDetector = heartDetector,
        arenaDetector = arenaDetector,
        boneDetector = boneDetector,
        blasterDetector = blasterDetector,
        modeDetector = modeDetector,
        tracker = tracker
    )
    private val predictor = CollisionPredictor()

    init {
        GameRegistry.register(this)
    }

    // ==================== OBSERVADOR ====================

    override fun createObserver(): GameObserver = UndertaleObserver()

    override fun createDetector(): GameDetector = UndertaleDetector()

    // ==================== JUGADOR ====================

    override fun createPlayerTracker(): PlayerTracker = HeartPlayerTracker()

    // ==================== PELIGROS ====================

    override fun createDangerAnalyzer(): DangerAnalyzer = UndertaleDangerAnalyzer()

    // ==================== OBJETIVOS ====================

    override fun createObjectiveEvaluator(): ObjectiveEvaluator = SurvivalObjective()

    // ==================== CONTROLES ====================

    override fun createController(): GameControllerAdapter = UndertaleControllerAdapter()

    // ==================== PROGRESO ====================

    override fun createProgressTracker(): ProgressTracker = UndertaleProgressTracker()

    // ==================== PERFIL INICIAL ====================

    override fun createInitialProfile(): GameProfile =
        GameProfile(
            gameId = gameId,
            detectionConfig = DetectionConfig(
                method = DetectionMethod.VISION,
                confidenceThreshold = 0.6f,
                roiRadius = 120,
                arenaRecheckInterval = 30
            ),
            controlConfig = ControlConfig(
                scheme = ControlScheme.DPAD,
                dpadCenterX = 540f,
                dpadCenterY = 1900f,
                dpadRadius = 120f,
                gestureDurationMs = 80
            ),
            objectives = listOf(
                Objective(id = "survive", description = "Sobrevivir los ataques", type = ObjectiveType.SURVIVE)
            ),
            knownPatterns = emptyList()
        )

    // ==================== IMPLEMENTACIONES INTERNAS ====================

    private inner class UndertaleObserver : GameObserver {
        override fun observe(frame: CaptureFrame): GameObservation {
            val result = detectAll(frame.bitmap, frame.captureTimeNanos, 0)
            return GameObservation(
                frame = frame,
                playerState = result.player,
                dangers = result.dangers,
                arena = result.arena,
                heartMode = result.heartMode,
                timestampNs = frame.captureTimeNanos
            )
        }
    }

    private inner class UndertaleDetector : GameDetector {
        override fun detect(bitmap: Bitmap): DetectionResult {
            val result = detectAll(bitmap, System.currentTimeMillis() * 1_000_000, 0)
            return DetectionResult(
                dangers = result.dangers,
                player = result.player,
                arena = result.arena,
                heartMode = result.heartMode
            )
        }
    }

    private class HeartPlayerTracker : PlayerTracker {
        private var lastState: PlayerState? = null
        override fun track(observation: GameObservation): PlayerState? {
            lastState = observation.playerState
            return lastState
        }
        override fun reset() { lastState = null }
    }

    private class UndertaleDangerAnalyzer : DangerAnalyzer {
        override fun analyze(observation: GameObservation): List<Danger> = observation.dangers
        override fun reset() {}
    }

    private class SurvivalObjective : ObjectiveEvaluator {
        override fun evaluate(state: GameState): ObjectiveResult {
            val dangerLevel = if (state.dangers.isEmpty()) 0f else 0.5f
            val recommended = if (dangerLevel > 0.5f) GameAction(ActionType.LEFT) else GameAction(ActionType.NONE)
            return ObjectiveResult(
                isSafe = dangerLevel < 0.3f,
                dangerLevel = dangerLevel,
                recommendedAction = recommended,
                reason = if (dangerLevel < 0.3f) "Área segura" else "Peligro detectado"
            )
        }
        override fun isVictory(state: GameState): Boolean = false
        override fun isDefeat(state: GameState): Boolean = false
        override fun isPhaseChange(state: GameState): Boolean = false
    }

    private class UndertaleControllerAdapter : GameControllerAdapter {
        private val controller = GameController()
        override fun execute(action: GameAction): Boolean {
            return when (action.type) {
                ActionType.UP -> controller.move(GameController.Direction.UP)
                ActionType.DOWN -> controller.move(GameController.Direction.DOWN)
                ActionType.LEFT -> controller.move(GameController.Direction.LEFT)
                ActionType.RIGHT -> controller.move(GameController.Direction.RIGHT)
                ActionType.NONE -> false
                ActionType.TAP -> controller.isServiceAvailable()
                ActionType.SWIPE -> controller.isServiceAvailable()
            }
        }
        override fun calibrate(params: Map<String, Float>) {
            params["centerX"]?.let { controller.calibrate(it, params["centerY"] ?: 1900f, params["radius"] ?: 120f) }
        }
        override fun isAvailable(): Boolean = controller.isServiceAvailable()
        override fun reset() {}
    }

    private class UndertaleProgressTracker : ProgressTracker {
        override fun update(state: GameState): ProgressEvent? = null
        override fun reset() {}
    }

    // ==================== MÉTODOS AUXILIARES ====================

    private data class DetectResult(
        val player: PlayerState?,
        val dangers: List<Danger>,
        val arena: Arena?,
        val heartMode: HeartMode?
    )

    private fun detectAll(
        bitmap: Bitmap,
        timestampNs: Long,
        frameNumber: Int
    ): DetectResult {
        // Detectar corazón y modo
        val heart = heartDetector.detect(bitmap, useRoi = true)
        val arena = arenaDetector.detect(bitmap)
        val heartModeDetection = modeDetector.detect(heart, arena)

        // Detectar peligros (solo en ROI de arena)
        val bones = boneDetector.detect(bitmap, arena)
        val blasters = blasterDetector.detect(bitmap, arena)

        val allDangers = bones.map { b ->
            com.undertaleai.game.Danger(b.x, b.y, com.undertaleai.game.DangerType.PROJECTILE, b.confidence, 0f, 0f, b.width)
        } + blasters.map { b ->
            com.undertaleai.game.Danger(b.x, b.y, com.undertaleai.game.DangerType.PROJECTILE, b.confidence, 0f, 0f, b.width)
        }

        val playerState = heart?.let { h ->
            PlayerState(
                x = h.x,
                y = h.y,
                mode = null,
                confidence = h.confidence
            )
        }

        return DetectResult(
            player = playerState,
            dangers = allDangers,
            arena = arena?.let { a ->
                Arena(a.left.toFloat(), a.top.toFloat(), a.right.toFloat(), a.bottom.toFloat(), a.confidence)
            },
            heartMode = null
        )
    }
}
