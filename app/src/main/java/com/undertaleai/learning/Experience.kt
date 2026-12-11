package com.undertaleai.learning

import com.undertaleai.vision.DangerType

/**
 * Una experiencia (observación + acción + recompensa) para aprendizaje por imitación/refuerzo.
 * Serializable a JSON para persistencia.
 *
 * Campos añadidos en Fase 4:
 *  - sessionId: identificador de la sesión de juego para agrupar experiencias
 *  - timestampNs: marca de tiempo del frame (nanosegundos)
 *  - heartMode: modo del corazón en el momento de la experiencia
 *  - predictionConfidence: confianza de la predicción de colisión (0..1)
 *  - dangerCount: número de peligros activos en ese frame
 *  - nearestDangerDist: distancia al peligro más cercano
 */
data class Experience(
    val frame: Int,
    val hx: Float,
    val hy: Float,
    val hazards: List<FloatArray>, // cada uno [x, y, vx, vy, cls, type]
    val action: String,            // NONE/UP/DOWN/LEFT/RIGHT
    val reward: Float,
    val hp: Int,
    val result: String,            // "hit" | "safe" | "unknown"
    val sessionId: String = "",
    val timestampNs: Long = 0,
    val heartMode: String = "UNKNOWN",
    val predictionConfidence: Float = 0.0f,
    val dangerCount: Int = 0,
    val nearestDangerDist: Float = -1.0f
) {
    /** Crea una Experience a partir de los campos básicos (compatibilidad hacia atrás). */
    constructor(
        frame: Int,
        hx: Float,
        hy: Float,
        hazards: List<FloatArray>,
        action: String,
        reward: Float,
        hp: Int,
        result: String
    ) : this(
        frame, hx, hy, hazards, action, reward, hp, result,
        sessionId = "", timestampNs = 0, heartMode = "UNKNOWN",
        predictionConfidence = 0.0f, dangerCount = hazards.size,
        nearestDangerDist = if (hazards.isEmpty()) -1.0f else hazards.minOfOrNull {
            kotlin.math.hypot((it[0] - hx).toDouble(), (it[1] - hy).toDouble()).toFloat()
        } ?: -1.0f
    )

    /** Convierte a una representación de mapa para depuración o exportación. */
    fun toMap(): Map<String, Any> {
        return mapOf(
            "frame" to frame,
            "hx" to hx,
            "hy" to hy,
            "action" to action,
            "reward" to reward,
            "hp" to hp,
            "result" to result,
            "sessionId" to sessionId,
            "timestampNs" to timestampNs,
            "heartMode" to heartMode,
            "predictionConfidence" to predictionConfidence,
            "dangerCount" to dangerCount,
            "nearestDangerDist" to nearestDangerDist
        )
    }
}

/**
 * Resultado de una decisión tomada por el agente, usado para aprendizaje.
 */
data class DecisionRecord(
    val frame: Int,
    val hx: Float,
    val hy: Float,
    val chosenAction: String,
    val alternativeActions: List<String>,
    val dangerBefore: Float,
    val dangerAfter: Float,
    val reward: Float,
    val heartMode: String,
    val sessionId: String,
    val timestampNs: Long = 0
)
