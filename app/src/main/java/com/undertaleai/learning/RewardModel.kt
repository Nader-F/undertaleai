package com.undertaleai.learning

import com.undertaleai.vision.Danger

/**
 * Modelo de recompensas para aprendizaje por refuerzo.
 *
 * Define cómo se puntúa cada transición (estado, acción, siguiente estado).
 * No entrena ningún modelo; solo calcula la señal de recompensa.
 */
class RewardModel {

    companion object {
        const val REWARD_SAFE = 0.1f
        const val REWARD_HIT = -1.0f
        const val REWARD_HP_LOST = -2.0f
        const val REWARD_FRAME_SURVIVED = 0.01f
        const val DANGER_PENALTY_FACTOR = 0.5f
    }

    /**
     * Calcula la recompensa de un paso.
     *
     * @param hpBefore vida antes del paso
     * @param hpAfter vida después del paso
     * @param dangers peligros cercanos después del paso
     * @param hx, hy posición del corazón después del paso
     * @param survived si el corazón sobrevivió el frame
     */
    fun reward(
        hpBefore: Int,
        hpAfter: Int,
        dangers: List<Danger>,
        hx: Float,
        hy: Float,
        survived: Boolean
    ): Float {
        var r = 0f
        if (!survived) r += REWARD_HIT
        if (hpAfter < hpBefore) r += REWARD_HP_LOST * (hpBefore - hpAfter)
        if (survived) r += REWARD_FRAME_SURVIVED
        // Penalizar estar cerca de peligros
        for (d in dangers) {
            val dist = kotlin.math.hypot((d.x - hx).toDouble(), (d.y - hy).toDouble()).toFloat()
            if (dist < 40f) {
                r -= DANGER_PENALTY_FACTOR * d.confidence / (dist + 1f)
            }
        }
        if (survived && hpAfter == hpBefore && dangers.isEmpty()) r += REWARD_SAFE
        return r
    }
}

/**
 * Transición individual para aprendizaje por refuerzo.
 */
data class RlTransition(
    val state: FloatArray,      // vector de estado (posición corazón, peligros, arena)
    val action: Int,            // índice de acción (0=NONE,1=UP,2=DOWN,3=LEFT,4=RIGHT)
    val reward: Float,
    val nextState: FloatArray,
    val done: Boolean
)
