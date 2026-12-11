package com.undertaleai.ai

import com.undertaleai.control.GameController
import com.undertaleai.prediction.CollisionPredictor
import com.undertaleai.vision.Danger
import com.undertaleai.vision.HeartMode
import kotlin.math.hypot

/**
 * Controlador determinista: elige el movimiento más seguro mediante predicción geométrica.
 *
 * Mejoras con modos del corazón:
 *  - Considera el modo de movimiento (normal vs gravedad) al evaluar candidatos
 *  - En modo gravedad, el corazón se desplaza continuamente en una dirección
 *  - Usa zonas seguras del predictor cuando están disponibles
 *  - Evalúa velocidad actual del corazón para anticipar posición futura
 */
class DeterministicController(private val predictor: CollisionPredictor = CollisionPredictor()) {

    data class Decision(
        val direction: GameController.Direction,
        val danger: Float,
        val reason: String
    )

    companion object {
        const val DEFAULT_STEP = 8f
        const val GRAVITY_STEP = 6f // paso más corto en modo gravedad (menos control)
    }

    /**
     * Decide el movimiento del corazón.
     *
     * @param hx,hy posición actual del corazón
     * @param dangers peligros actuales (visualmente detectados)
     * @param border límites [x0,y0,x1,y1] (idealborder)
     * @param mode modo actual del corazón (afecta cómo se mueve)
     * @param safeZones zonas seguras calculadas por el predictor (opcional)
     * @param hvx,hvy velocidad actual del corazón (para modo gravedad)
     */
    fun decide(
        hx: Float, hy: Float,
        dangers: List<Danger>,
        border: FloatArray? = null,
        mode: HeartMode = HeartMode.NORMAL,
        safeZones: List<CollisionPredictor.SafeZone>? = null,
        hvx: Float = 0f,
        hvy: Float = 0f
    ): Decision {
        val step = when (mode) {
            HeartMode.NORMAL, HeartMode.ALTERNATIVE -> DEFAULT_STEP
            HeartMode.GRAVITY_DOWN, HeartMode.GRAVITY_UP,
            HeartMode.GRAVITY_LEFT, HeartMode.GRAVITY_RIGHT -> GRAVITY_STEP
            HeartMode.UNKNOWN -> DEFAULT_STEP
        }

        val current = predictor.dangerAt(hx, hy, dangers)
        var best = Decision(GameController.Direction.NONE, current, "quieto")

        // Candidatos: las 4 direcciones cardinales
        val candidates = listOf(
            GameController.Direction.UP to Pair(hx, hy - step),
            GameController.Direction.DOWN to Pair(hx, hy + step),
            GameController.Direction.LEFT to Pair(hx - step, hy),
            GameController.Direction.RIGHT to Pair(hx + step, hy)
        )

        for ((dir, pos) in candidates) {
            val nx = pos.first
            val ny = pos.second

            // Respeta los límites de la arena
            if (border != null && border.size >= 4) {
                if (nx < border[0] || nx > border[1] || ny < border[2] || ny > border[3]) continue
            }

            // En modo gravedad, el corazón seguirá moviéndose en la dirección de gravedad
            // después de este paso, por lo que ajustamos la posición evaluada
            val evalX = when (mode) {
                HeartMode.GRAVITY_RIGHT -> nx + step
                HeartMode.GRAVITY_LEFT -> nx - step
                else -> nx
            }
            val evalY = when (mode) {
                HeartMode.GRAVITY_DOWN -> ny + step
                HeartMode.GRAVITY_UP -> ny - step
                else -> ny
            }

            val d = predictor.dangerAt(evalX, evalY, dangers)

            // Bonificación si la posición cae dentro de una zona segura conocida
            val safeBonus = if (safeZones != null) {
                val minZoneDanger = safeZones.minByOrNull { it.danger }?.danger ?: 0f
                if (d <= minZoneDanger * 1.5f) -5f else 0f // bonificar zonas seguras
            } else 0f

            val adjustedDanger = d + safeBonus

            if (adjustedDanger < best.danger) {
                best = Decision(dir, adjustedDanger, "esquivar (modo=${mode.name})")
            }
        }

        return best
    }

    /** Aplica la decisión al controlador. Devuelve true si se envió un gesto. */
    fun act(controller: GameController, decision: Decision): Boolean =
        controller.move(decision.direction)

    /**
     * Determina si el corazón puede moverse libremente o está sujeto a gravedad.
     */
    fun isGravityMode(mode: HeartMode): Boolean =
        mode != HeartMode.NORMAL && mode != HeartMode.ALTERNATIVE && mode != HeartMode.UNKNOWN

    /**
     * Devuelve el vector de gravedad para un modo dado.
     */
    fun gravityVector(mode: HeartMode): Pair<Float, Float> =
        when (mode) {
            HeartMode.GRAVITY_DOWN -> 0f to 1f
            HeartMode.GRAVITY_UP -> 0f to -1f
            HeartMode.GRAVITY_RIGHT -> 1f to 0f
            HeartMode.GRAVITY_LEFT -> -1f to 0f
            else -> 0f to 0f
        }
}
