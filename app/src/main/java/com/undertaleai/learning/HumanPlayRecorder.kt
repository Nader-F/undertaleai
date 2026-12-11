package com.undertaleai.learning

import com.undertaleai.core.telemetry.UaiHazard
import com.undertaleai.vision.Danger
import com.undertaleai.vision.HeartMode

/**
 * Registro de partidas humanas para aprendizaje por imitación.
 *
 * Durante el modo APRENDER, el jugador humano controla el juego y esta clase registra:
 *  - Observaciones (posición del corazón, peligros detectados, arena)
 *  - Acciones humanas (dirección elegida)
 *  - Tiempo de cada acción
 *  - Cambios de estado (vida, turno)
 *  - Confianza de las predicciones del agente (para comparar con decisiones humanas)
 *  - Modo del corazón y límites de arena
 *
 * Los registros se pueden exportar a JSON mediante JsonStorage para entrenar después.
 */
class HumanPlayRecorder {

    data class HumanStep(
        val frame: Int,
        val hx: Float,
        val hy: Float,
        val dangers: List<FloatArray>, // [x, y, vx, vy, typeCode, confidence]
        val action: String,            // NONE/UP/DOWN/LEFT/RIGHT
        val deltaTimeMs: Long,
        val hp: Int,
        val result: String,            // "safe" | "hit" | "unknown"
        val heartMode: String = "UNKNOWN",
        val predictionConfidence: Float = 0.0f,
        val arenaBorder: FloatArray = floatArrayOf(0f, 0f, 0f, 0f)
    )

    private val steps = ArrayList<HumanStep>()
    private var lastFrameTimeNs: Long = -1
    var sessionId: String = ""
        private set

    /** Inicia una nueva sesión de registro. */
    fun startSession(id: String) {
        sessionId = id
        steps.clear()
        lastFrameTimeNs = -1
    }

    /** Registra un paso humano (observación + acción). */
    fun record(
        frame: Int,
        hx: Float,
        hy: Float,
        dangers: List<Danger>,
        action: String,
        hp: Int,
        result: String = "unknown",
        heartMode: HeartMode? = null,
        predictionConfidence: Float = 0.0f,
        arenaBorder: FloatArray = floatArrayOf(0f, 0f, 0f, 0f)
    ) {
        val nowNs = System.currentTimeMillis() * 1_000_000
        val deltaMs = if (lastFrameTimeNs < 0) 0L else (nowNs - lastFrameTimeNs) / 1_000_000
        lastFrameTimeNs = nowNs

        val dArray = dangers.map { d ->
            floatArrayOf(d.x, d.y, 0f, 0f, typeCode(d.type), d.confidence)
        }
        steps.add(HumanStep(
            frame, hx, hy, dArray, action, deltaMs, hp, result,
            heartMode?.name ?: "UNKNOWN", predictionConfidence, arenaBorder
        ))
    }

    /** Registra un paso humano usando peligros ya serializados (FloatArray). */
    fun recordRaw(
        frame: Int,
        hx: Float,
        hy: Float,
        dangers: List<FloatArray>,
        action: String,
        hp: Int,
        result: String = "unknown",
        heartMode: String = "UNKNOWN",
        predictionConfidence: Float = 0.0f,
        arenaBorder: FloatArray = floatArrayOf(0f, 0f, 0f, 0f)
    ) {
        val nowNs = System.currentTimeMillis() * 1_000_000
        val deltaMs = if (lastFrameTimeNs < 0) 0L else (nowNs - lastFrameTimeNs) / 1_000_000
        lastFrameTimeNs = nowNs
        steps.add(HumanStep(frame, hx, hy, dangers, action, deltaMs, hp, result, heartMode, predictionConfidence, arenaBorder))
    }

    private fun typeCode(t: com.undertaleai.vision.DangerType): Float =
        when (t) {
            com.undertaleai.vision.DangerType.BONE -> 1f
            com.undertaleai.vision.DangerType.BLASTER -> 2f
            com.undertaleai.vision.DangerType.OTHER -> 3f
        }

    /** Devuelve todos los pasos registrados. */
    val stepsList: List<HumanStep> get() = steps

    /** Cuenta de pasos registrados. */
    val count: Int get() = steps.size

    /** Limpia el registro. */
    fun clear() { steps.clear(); lastFrameTimeNs = -1 }

    /** Convierte a lista de Experience (para almacenamiento/entrenamiento). */
    fun toExperiences(): List<Experience> =
        steps.map { s ->
            Experience(
                frame = s.frame,
                hx = s.hx,
                hy = s.hy,
                hazards = s.dangers,
                action = s.action,
                reward = if (s.result == "hit") -1f else if (s.result == "safe") 0.1f else 0f,
                hp = s.hp,
                result = s.result,
                sessionId = sessionId,
                timestampNs = System.currentTimeMillis() * 1_000_000,
                heartMode = s.heartMode,
                predictionConfidence = s.predictionConfidence,
                dangerCount = s.dangers.size,
                nearestDangerDist = if (s.dangers.isEmpty()) -1.0f else s.dangers.minOfOrNull {
                    kotlin.math.hypot((it[0] - s.hx).toDouble(), (it[1] - s.hy).toDouble()).toFloat()
                } ?: -1.0f
            )
        }

    /** Exporta los pasos como lista de mapas (para depuración/exportación). */
    fun toMaps(): List<Map<String, Any>> =
        steps.map { s ->
            mapOf(
                "frame" to s.frame,
                "hx" to s.hx,
                "hy" to s.hy,
                "action" to s.action,
                "deltaTimeMs" to s.deltaTimeMs,
                "hp" to s.hp,
                "result" to s.result,
                "heartMode" to s.heartMode,
                "predictionConfidence" to s.predictionConfidence,
                "dangerCount" to s.dangers.size,
                "sessionId" to sessionId
            )
        }
}
