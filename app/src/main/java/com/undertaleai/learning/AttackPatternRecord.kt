package com.undertaleai.learning

/**
 * Registro individual de un patrón de ataque observado.
 *
 * Creado en Fase 4: JsonStorage lo importa para persistir patrones, pero la
 * clase no existía. Campos alineados con ReinforcementPreparation.recordAttackPattern
 * (descripción, frame, número de peligros, resultado) más confianza, sesión y
 * marca de tiempo para poder filtrar por calidad de la observación.
 */
data class AttackPatternRecord(
    val patternDescription: String,
    val frame: Int,
    val dangerCount: Int,
    val result: String,            // "hit" | "safe" | "unknown"
    val confidence: Float = 0.0f,
    val sessionId: String = "",
    val timestampNs: Long = 0
) {
    /** Clave normalizada del patrón (minúsculas), igual que en ReinforcementPreparation. */
    val normalizedKey: String get() = patternDescription.lowercase()

    /** Convierte a una representación de mapa para depuración o exportación. */
    fun toMap(): Map<String, Any> {
        return mapOf(
            "pattern" to normalizedKey,
            "frame" to frame,
            "dangerCount" to dangerCount,
            "result" to result,
            "confidence" to confidence,
            "sessionId" to sessionId,
            "timestampNs" to timestampNs
        )
    }
}
