package com.undertaleai.learning

import com.undertaleai.core.telemetry.UaiHazard
import com.undertaleai.vision.Danger
import com.undertaleai.vision.HeartMode
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Preparación de la arquitectura de aprendizaje por refuerzo (sin entrenar todavía).
 *
 * Define:
 *  - Espacio de estados (vector numérico derivado de observaciones)
 *  - Espacio de acciones (5 direcciones)
 *  - Buffer de experiencias (replay buffer ligero)
 *  - Estructura de una política tabular o de red ligera (placeholder)
 *
 * Mejoras Fase 4:
 *  - Umbral de confianza: decisiones con confianza baja no se convierten en reglas automáticas
 *  - Comparador de decisiones alternativas: simula qué pasaría con otra acción
 *  - Registro de patrones de ataque reconocidos
 *
 * Esta clase solo prepara las estructuras y guarda/ carga experiencias.
 * NO entrena ningún modelo. El entrenamiento se habilitará solo tras verificar
 * observación y control reales en dispositivo.
 */
class ReinforcementPreparation {

    enum class Action(val id: Int, val actionName: String) {
        NONE(0, "NONE"), UP(1, "UP"), DOWN(2, "DOWN"), LEFT(3, "LEFT"), RIGHT(4, "RIGHT")
    }

    companion object {
        const val STATE_SIZE = 12 // [hx, hy, hspeed, vspeed, hp, maxhp, km, nDangers, minDangerDist, arenaW, arenaH, frameMod]
        const val ACTION_COUNT = 5
        const val MAX_BUFFER = 10000
        /** Umbral mínimo de confianza para que una decisión se considere "aprendizaje válido". */
        const val CONFIDENCE_THRESHOLD = 0.6f
        /** Umbral para considerar que una experiencia es negativa (evitar en futuro). */
        const val NEGATIVE_REWARD_THRESHOLD = -0.5f
    }

    /** Buffer circular de experiencias para RL. */
    private val buffer = ArrayList<RlTransition>(MAX_BUFFER)

    /** Experiencias positivas (recompensa >= 0) para aprendizaje por imitación. */
    private val positiveExperiences = ArrayList<Experience>()

    /** Experiencias negativas (recompensa < umbral) para evitar repetir. */
    private val negativeExperiences = ArrayList<Experience>()

    /** Patrones de ataque reconocidos: clave = descripción del patrón, valor = contador. */
    private val attackPatterns = mutableMapOf<String, Int>()

    /** Historial de decisiones tomadas con su confianza y resultado. */
    private val decisionHistory = ArrayList<DecisionRecord>()

    /** Registros individuales de patrones de ataque observados (Fase 4). */
    private val attackPatternRecordList = ArrayList<AttackPatternRecord>()

    /** Añade una transición al buffer (descartando la más antigua si está lleno). */
    fun addTransition(t: RlTransition) {
        if (buffer.size >= MAX_BUFFER) buffer.removeAt(0)
        buffer.add(t)
    }

    /** Devuelve una muestra aleatoria del buffer (para entrenamiento futuro). */
    fun sample(batchSize: Int): List<RlTransition> {
        if (buffer.isEmpty()) return emptyList()
        val n = minOf(batchSize, buffer.size)
        val indices = (0 until buffer.size).shuffled()
        return indices.take(n).map { buffer[it] }
    }

    /** Cuenta de transiciones almacenadas. */
    val size: Int get() = buffer.size

    /** Limpia el buffer. */
    fun clearBuffer() { buffer.clear() }

    /** Construye un vector de estado a partir de observaciones. */
    fun buildState(
        hx: Float, hy: Float, hspeed: Float, vspeed: Float,
        hp: Int, maxHp: Int, km: Int,
        dangers: List<UaiHazard>,
        arenaW: Float, arenaH: Float,
        frame: Int
    ): FloatArray {
        val state = FloatArray(STATE_SIZE)
        state[0] = hx
        state[1] = hy
        state[2] = hspeed
        state[3] = vspeed
        state[4] = hp.toFloat()
        state[5] = maxHp.toFloat()
        state[6] = km.toFloat()
        state[7] = dangers.size.toFloat()
        // Distancia al peligro más cercano
        var minDist = Float.MAX_VALUE
        for (d in dangers) {
            val dist = kotlin.math.hypot((d.x - hx).toDouble(), (d.y - hy).toDouble()).toFloat()
            if (dist < minDist) minDist = dist
        }
        state[8] = if (minDist == Float.MAX_VALUE) -1f else minDist
        state[9] = arenaW
        state[10] = arenaH
        state[11] = (frame % 100).toFloat() / 100f // fase del turno normalizada
        return state
    }

    // ========================================================================
    // Mejoras Fase 4: Experiencias positivas/negativas
    // ========================================================================

    /** Añade una experiencia clasificada por su recompensa. */
    fun addExperience(exp: Experience) {
        if (exp.reward >= NEGATIVE_REWARD_THRESHOLD) {
            positiveExperiences.add(exp)
        } else {
            negativeExperiences.add(exp)
        }
    }

    /** Devuelve experiencias positivas (para aprender qué funcionó). */
    val positiveExperienceCount: Int get() = positiveExperiences.size

    /** Devuelve experiencias negativas (para evitar repetir). */
    val negativeExperienceCount: Int get() = negativeExperiences.size

    /** Todas las experiencias almacenadas. */
    val allExperiences: List<Experience> get() = positiveExperiences + negativeExperiences

    /** Limpia todas las experiencias. */
    fun clearExperiences() {
        positiveExperiences.clear()
        negativeExperiences.clear()
    }

    // ========================================================================
    // Mejoras Fase 4: Comparador de decisiones alternativas
    // ========================================================================

    /**
     * Registra una decisión tomada con sus alternativas y el resultado.
     * Se usa para comparar qué habría pasado con otra acción.
     */
    fun recordDecision(record: DecisionRecord) {
        decisionHistory.add(record)
        // Mantener solo las últimas 1000 decisiones para no consumir memoria excesiva
        if (decisionHistory.size > 1000) {
            decisionHistory.removeAt(0)
        }
    }

    /** Devuelve el historial de decisiones. */
    val decisionHistoryList: List<DecisionRecord> get() = decisionHistory

    /**
     * Compara la decisión tomada con alternativas posibles.
     * Devuelve un mapa con cada acción alternativa y su peligro estimado.
     *
     * @param hx,hy posición del corazón
     * @param dangers peligros actuales
     * @param chosenAction acción que se tomó
     * @param alternativeActions acciones alternativas a evaluar
     * @param border límites de la arena
     * @return mapa de acción -> peligro estimado en esa posición
     */
    fun compareAlternatives(
        hx: Float,
        hy: Float,
        dangers: List<Danger>,
        chosenAction: String,
        alternativeActions: List<String>,
        border: FloatArray? = null
    ): Map<String, Float> {
        val step = 8f
        val results = mutableMapOf<String, Float>()

        // Peligro de la posición actual (para referencia)
        results["current"] = dangerAt(hx, hy, dangers)

        for (alt in alternativeActions) {
            if (alt == chosenAction) continue
            val (nx, ny) = when (alt) {
                "UP" -> hx to (hy - step)
                "DOWN" -> hx to (hy + step)
                "LEFT" -> (hx - step) to hy
                "RIGHT" -> (hx + step) to hy
                else -> hx to hy
            }

            // Respeta bordes de arena
            val validX = if (border != null && border.size >= 4) nx.coerceIn(border[0], border[1]) else nx
            val validY = if (border != null && border.size >= 4) ny.coerceIn(border[2], border[3]) else ny

            results[alt] = dangerAt(validX, validY, dangers)
        }

        return results
    }

    /** Puntúa una posición candidata (menor = más segura). */
    fun dangerAt(x: Float, y: Float, dangers: List<Danger>): Float {
        var danger = 0f
        for (d in dangers) {
            val d2 = hypot((d.x - x).toDouble(), (d.y - y).toDouble()).toFloat()
            danger += if (d2 < 1f) 1000f * d.confidence else (100f / (d2 + 1f)) * d.confidence
        }
        return danger
    }

    /**
     * Indica si una decisión tiene suficiente confianza para ser considerada aprendizaje válido.
     * Decisiones con confianza por debajo del umbral no se convierten en reglas automáticas.
     */
    fun isConfidenceValid(confidence: Float): Boolean =
        confidence >= CONFIDENCE_THRESHOLD

    // ========================================================================
    // Mejoras Fase 4: Reconocimiento de patrones de ataque
    // ========================================================================

    /**
     * Registra un patrón de ataque observado.
     *
     * @param patternDescription descripción legible del patrón (ej. "blaster_derecha", "huesos_verticales")
     * @param frame frame en el que se observó
     * @param dangerCount número de peligros en el patrón
     * @param result resultado ("hit", "safe", "unknown")
     */
    fun recordAttackPattern(
        patternDescription: String,
        frame: Int,
        dangerCount: Int,
        result: String,
        confidence: Float = 0.0f,
        sessionId: String = ""
    ) {
        val record = AttackPatternRecord(
            patternDescription = patternDescription,
            frame = frame,
            dangerCount = dangerCount,
            result = result,
            confidence = confidence,
            sessionId = sessionId
        )
        recordAttackPatternRecord(record)
    }

    /** Registra un patrón de ataque completo, actualizando contador y lista. */
    fun recordAttackPatternRecord(record: AttackPatternRecord) {
        val key = record.patternDescription.lowercase()
        attackPatterns[key] = (attackPatterns[key] ?: 0) + 1
        attackPatternRecordList.add(record)
    }

    /** Registros individuales de patrones de ataque observados. */
    val attackPatternRecords: List<AttackPatternRecord> get() = attackPatternRecordList.toList()

    /** Devuelve todos los patrones de ataque registrados con sus conteos. */
    val attackPatternCounts: Map<String, Int> get() = attackPatterns.toMap()

    /** Devuelve el patrón más frecuente (o null si no hay). */
    val mostFrequentPattern: Pair<String, Int>? get() =
        attackPatterns.maxByOrNull { it.value }?.let { it.key to it.value }

    /** Limpia los patrones de ataque registrados. */
    fun clearAttackPatterns() {
        attackPatterns.clear()
        attackPatternRecordList.clear()
    }

    // ========================================================================
    // Fase 4: Consulta de experiencias previas similares
    // ========================================================================

    /**
     * Cuenta acciones de experiencias positivas y con confianza válida
     * observadas cerca de (hx, hy). Solo experiencias con
     * predictionConfidence >= CONFIDENCE_THRESHOLD cuentan como aprendizaje
     * válido; el resto se ignora deliberadamente.
     */
    fun actionsNear(hx: Float, hy: Float, radius: Float): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        for (exp in positiveExperiences) {
            if (!isConfidenceValid(exp.predictionConfidence)) continue
            val dist = hypot((exp.hx - hx).toDouble(), (exp.hy - hy).toDouble()).toFloat()
            if (dist <= radius) {
                counts[exp.action] = (counts[exp.action] ?: 0) + 1
            }
        }
        return counts
    }

    /** Acción más repetida en experiencias similares válidas (o null). */
    fun suggestedActionNear(hx: Float, hy: Float, radius: Float): String? =
        actionsNear(hx, hy, radius).maxByOrNull { it.value }?.key

    /** Número de experiencias válidas consideradas similares a (hx, hy). */
    fun similarExperienceCount(hx: Float, hy: Float, radius: Float): Int =
        actionsNear(hx, hy, radius).values.sum()

    /** Limpia el historial de decisiones. */
    fun clearDecisionHistory() { decisionHistory.clear() }

    /** Total de decisiones registradas. */
    val decisionCount: Int get() = decisionHistory.size
}
