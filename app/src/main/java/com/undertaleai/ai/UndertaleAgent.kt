package com.undertaleai.ai

import com.undertaleai.ai.DeterministicController.Decision
import com.undertaleai.capture.CaptureFrame
import com.undertaleai.capture.UaiCaptureProcessor
import com.undertaleai.control.GameController
import com.undertaleai.core.telemetry.UaiPacket
import com.undertaleai.learning.DecisionRecord
import com.undertaleai.learning.Experience
import com.undertaleai.learning.ReinforcementPreparation
import com.undertaleai.prediction.CollisionPredictor
import com.undertaleai.vision.Danger
import com.undertaleai.vision.DangerDetector
import com.undertaleai.vision.HeartDetector
import com.undertaleai.vision.HeartMode
import com.undertaleai.vision.HeartModeDetector
import com.undertaleai.vision.tracking.ObjectTracker

/**
 * Agente autónomo de Undertale (orquestador del pipeline completo).
 *
 * Conecta los módulos:
 *  1. Captura (frame de pantalla)
 *  2. Telemetría UAI (paquete interno del juego, si está disponible)
 *  3. Visión + Tracking (corazón, arena, huesos, blasters, modo del corazón)
 *  4. Predicción (colisiones, zonas seguras usando objetos rastreados)
 *  5. Decisión (controlador determinista consciente del modo del corazón)
 *  6. Control (gestos al juego vía AccessibilityService)
 *
 * No entrena ningún modelo. Expone decisiones y métricas para la UI y el registro.
 */
class UndertaleAgent(
    private val uaiProcessor: UaiCaptureProcessor = UaiCaptureProcessor(),
    private val dangerDetector: DangerDetector = DangerDetector(),
    private val predictor: CollisionPredictor = CollisionPredictor(),
    private val controller: DeterministicController = DeterministicController(predictor),
    private val gameController: GameController,
    /**
     * Preparación de aprendizaje (Fase 4). Si se inyecta, el agente consulta
     * experiencias previas similares antes de devolver la salida y registra
     * la decisión de cada frame. La sugerencia es informativa: la decisión
     * ejecutada sigue siendo la del controlador determinista.
     */
    private val learning: ReinforcementPreparation? = null
) {

    companion object {
        /** Radio (px) alrededor del corazón para buscar experiencias similares. */
        const val EXPERIENCE_RADIUS = 40f
    }

    data class AgentOutput(
        val decision: Decision?,
        val dangers: List<Danger>,
        val trackedDangers: List<com.undertaleai.vision.tracking.TrackedObject>,
        val heartX: Float,
        val heartY: Float,
        val heartMode: HeartMode?,
        val heartModeConfidence: Float,
        val safeZones: List<CollisionPredictor.SafeZone>,
        val arenaLeft: Float,
        val arenaTop: Float,
        val arenaRight: Float,
        val arenaBottom: Float,
        val frameProcessed: Boolean,
        val frameNumber: Int,
        /** Acción más repetida en experiencias previas similares (Fase 4, informativa). */
        val experienceSuggestion: String? = null,
        /** Experiencias válidas cercanas consideradas para la sugerencia. */
        val similarExperiences: Int = 0
    ) {
        /** La decisión más reciente como dirección legible. */
        val directionName: String get() = decision?.direction?.name ?: "NONE"
    }

    /** Procesa un frame de captura y devuelve la acción a ejecutar. */
    fun processFrame(frame: CaptureFrame): AgentOutput {
        // 1. Telemetría UAI (paquete interno del juego, si está dibujado en pantalla)
        val processed = uaiProcessor.process(frame)
        val packet: UaiPacket? = processed.packet

        // 2. Visión + tracking + modo del corazón
        val dangerFrame = dangerDetector.detect(frame.bitmap, frame.captureTimeNanos)
        val heart = dangerFrame.heart
        val heartMode = dangerFrame.heartMode
        val arena = dangerFrame.arena
        val trackedDangers = dangerFrame.trackedDangers
        val allDangers = dangerFrame.allDangers

        // Posición del corazón: priorizar telemetría UAI, fallback a visión
        var hx = if (packet != null) packet.header.x else heart?.x ?: 0f
        var hy = if (packet != null) packet.header.y else heart?.y ?: 0f

        // 3. Límites de la arena
        val border = if (packet != null) packet.header.border else null
        val arenaLeft = border?.get(0) ?: arena?.left?.toFloat() ?: 0f
        val arenaTop = border?.get(1) ?: arena?.top?.toFloat() ?: 0f
        val arenaRight = border?.get(2) ?: arena?.right?.toFloat() ?: 800f
        val arenaBottom = border?.get(3) ?: arena?.bottom?.toFloat() ?: 600f

        // 4. Predicción de colisiones usando objetos rastreados (con velocidad)
        val threats = predictor.threats(trackedDangers, allDangers, hx, hy)

        // 5. Zonas seguras
        val safeZones = predictor.safeZones(
            arenaLeft, arenaTop, arenaRight, arenaBottom, hx, hy, allDangers
        )

        // 6. Decisión del controlador determinista (consciente del modo del corazón)
        val mode = heartMode?.mode ?: HeartMode.UNKNOWN
        val hvx = trackedDangers.firstOrNull { it.type == com.undertaleai.vision.DangerType.OTHER }?.vx ?: 0f
        val hvy = trackedDangers.firstOrNull { it.type == com.undertaleai.vision.DangerType.OTHER }?.vy ?: 0f

        val decision = controller.decide(
            hx = hx,
            hy = hy,
            dangers = allDangers,
            border = border,
            mode = mode,
            safeZones = safeZones,
            hvx = hvx,
            hvy = hvy
        )

        // 7. Ejecutar control
        var executed = false
        if (decision.direction != GameController.Direction.NONE) {
            executed = gameController.move(decision.direction)
        }

        // 8. Fase 4: consultar experiencias previas y registrar esta decisión.
        // La sugerencia NO sustituye a la decisión determinista; solo se expone
        // en AgentOutput para la UI y para análisis posterior.
        var experienceSuggestion: String? = null
        var similarExperiences = 0
        learning?.let { prep ->
            experienceSuggestion = prep.suggestedActionNear(hx, hy, EXPERIENCE_RADIUS)
            similarExperiences = prep.similarExperienceCount(hx, hy, EXPERIENCE_RADIUS)
            val confidence = heartMode?.confidence ?: 0f
            prep.addExperience(Experience(
                frame = dangerFrame.frameNumber,
                hx = hx,
                hy = hy,
                hazards = allDangers.map { d ->
                    floatArrayOf(d.x, d.y, 0f, 0f, dangerTypeCode(d.type), d.confidence)
                },
                action = decision.direction.name,
                reward = 0f, // desconocida hasta observar el siguiente frame
                hp = packet?.header?.hp ?: 0,
                result = "unknown",
                timestampNs = frame.captureTimeNanos,
                heartMode = mode.name,
                predictionConfidence = confidence,
                dangerCount = allDangers.size,
                nearestDangerDist = allDangers.minOfOrNull { d ->
                    kotlin.math.hypot((d.x - hx).toDouble(), (d.y - hy).toDouble()).toFloat()
                } ?: -1.0f
            ))
            prep.recordDecision(DecisionRecord(
                frame = dangerFrame.frameNumber,
                hx = hx,
                hy = hy,
                chosenAction = decision.direction.name,
                alternativeActions = listOf("UP", "DOWN", "LEFT", "RIGHT")
                    .filter { it != decision.direction.name },
                dangerBefore = predictor.dangerAt(hx, hy, allDangers),
                dangerAfter = decision.danger,
                reward = 0f,
                heartMode = mode.name,
                sessionId = "",
                timestampNs = frame.captureTimeNanos
            ))
        }

        return AgentOutput(
            decision = decision,
            dangers = allDangers,
            trackedDangers = trackedDangers,
            heartX = hx,
            heartY = hy,
            heartMode = mode,
            heartModeConfidence = heartMode?.confidence ?: 0f,
            safeZones = safeZones,
            arenaLeft = arenaLeft,
            arenaTop = arenaTop,
            arenaRight = arenaRight,
            arenaBottom = arenaBottom,
            frameProcessed = true,
            frameNumber = dangerFrame.frameNumber,
            experienceSuggestion = experienceSuggestion,
            similarExperiences = similarExperiences
        )
    }

    /** Mismo código de tipo que HumanPlayRecorder, para serializar peligros. */
    private fun dangerTypeCode(type: com.undertaleai.vision.DangerType): Float =
        when (type) {
            com.undertaleai.vision.DangerType.BONE -> 1f
            com.undertaleai.vision.DangerType.BLASTER -> 2f
            com.undertaleai.vision.DangerType.OTHER -> 3f
        }

    /** Indica si el servicio de control está disponible. */
    fun isControlAvailable(): Boolean = gameController.isServiceAvailable()

    /** Reinicia el estado de tracking y modo del corazón. */
    fun reset() {
        dangerDetector.reset()
    }

    /** Cantidad de peligros rastreados actualmente. */
    val activeDangerCount: Int get() = dangerDetector.activeDangerCount
}
