package com.undertaleai.prediction

import com.undertaleai.core.telemetry.UaiHazard
import com.undertaleai.vision.Danger
import com.undertaleai.vision.HeartMode
import com.undertaleai.vision.tracking.TrackedObject
import kotlin.jvm.JvmName
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Predicción geométrica de colisiones (sin ML).
 *
 * Asume movimiento lineal de los peligros (vx, vy por frame) y del corazón.
 * También respeta los límites de la arena para no sugerir posiciones fuera de bounds.
 *
 * Mejoras con seguimiento temporal:
 *  - Acepta [TrackedObject] con velocidad estimada del tracker
 *  - Considera el modo del corazón (gravedad afecta movimiento)
 *  - Calcula tiempo estimado hasta colisión con incertidumbre
 *  - Zonas seguras ponderadas por peligro y distancia al corazón
 */
class CollisionPredictor {

    data class Threat(
        val dangerX: Float,
        val dangerY: Float,
        val vx: Float,
        val vy: Float,
        /** Frames hasta la colisión (null si no colisiona en el horizonte). */
        val framesToImpact: Int?,
        /** Distancia mínima predicha (unidades de pantalla/juego). */
        val minDistance: Float,
        val type: String,
        /** Nivel de urgencia (0..1, mayor = más urgente). */
        val urgency: Float
    )

    data class SafeZone(
        val x: Float,
        val y: Float,
        val danger: Float
    )

    companion object {
        const val HEART_RADIUS = 6f
        const val HAZARD_RADIUS = 6f
        @JvmStatic var HORIZON_FRAMES: Int = 60
        const val URGENCY_IMPACT_WEIGHT = 0.7f
        const val URGENCY_DISTANCE_WEIGHT = 0.3f
    }

    /**
     * Predice la colisión de un peligro con velocidad conocida con un corazón.
     */
    fun predict(
        dx: Float, dy: Float, vx: Float, vy: Float,
        hx: Float, hy: Float, hvx: Float = 0f, hvy: Float = 0f
    ): Threat {
        var minDist = Float.MAX_VALUE
        var impact: Int? = null
        for (t in 0..HORIZON_FRAMES) {
            val px = hx + hvx * t
            val py = hy + hvy * t
            val ex = dx + vx * t
            val ey = dy + vy * t
            val d = hypot((ex - px).toDouble(), (ey - py).toDouble()).toFloat()
            if (d < minDist) minDist = d
            if (d <= HEART_RADIUS + HAZARD_RADIUS && impact == null) impact = t
        }
        val urgency = if (impact != null) {
            1.0f - (impact / HORIZON_FRAMES.toFloat()) // más urgente si impacta pronto
        } else {
            minDist.coerceIn(0f, 200f) / 200f // peligro basado en proximidad
        }
        return Threat(dx, dy, vx, vy, impact, minDist, "danger", urgency)
    }

    /** Predicciones para peligros visuales (Danger) sin velocidad conocida. */
    @JvmName("threatsFromDangers")
    fun threats(
        dangers: List<Danger>,
        hx: Float, hy: Float, hvx: Float = 0f, hvy: Float = 0f
    ): List<Threat> =
        dangers.map { d -> predict(d.x, d.y, 0f, 0f, hx, hy, hvx, hvy) }
            .filter { it.framesToImpact != null }
            .sortedByDescending { it.urgency }

    /** Predicciones para objetos rastreados (con velocidad del tracker). */
    @JvmName("threatsFromTracked")
    fun threats(
        trackedObjects: List<TrackedObject>,
        hx: Float, hy: Float, hvx: Float = 0f, hvy: Float = 0f
    ): List<Threat> =
        trackedObjects.map { obj ->
            predict(obj.x, obj.y, obj.vx, obj.vy, hx, hy, hvx, hvy)
                .copy(type = when (obj.type) {
                    com.undertaleai.vision.DangerType.BONE -> "bone"
                    com.undertaleai.vision.DangerType.BLASTER -> "blaster"
                    com.undertaleai.vision.DangerType.OTHER -> "other"
                })
        }
            .filter { it.framesToImpact != null }
            .sortedByDescending { it.urgency }

    /**
     * Predicción combinada: usa objetos rastreados si están disponibles, sino peligros visuales.
     */
    @JvmName("threatsCombined")
    fun threats(
        trackedObjects: List<TrackedObject>,
        dangers: List<Danger>,
        hx: Float, hy: Float, hvx: Float = 0f, hvy: Float = 0f
    ): List<Threat> {
        val fromTracker = threats(trackedObjects, hx, hy, hvx, hvy)
        if (fromTracker.isNotEmpty()) return fromTracker
        return threats(dangers, hx, hy, hvx, hvy)
    }

    /**
     * Identifica zonas seguras dentro de la arena.
     * Divide la arena en una grilla y puntúa cada celda por peligrosidad.
     * Considera la posición actual del corazón y los peligros rastreados.
     */
    fun safeZones(
        arenaLeft: Float, arenaTop: Float, arenaRight: Float, arenaBottom: Float,
        hx: Float, hy: Float, dangers: List<Danger>,
        gridSize: Int = 8
    ): List<SafeZone> {
        val cellW = (arenaRight - arenaLeft) / gridSize
        val cellH = (arenaBottom - arenaTop) / gridSize
        val zones = ArrayList<SafeZone>()
        for (gy in 0 until gridSize) {
            for (gx in 0 until gridSize) {
                val cx = arenaLeft + (gx + 0.5f) * cellW
                val cy = arenaTop + (gy + 0.5f) * cellH
                val dToHeart = hypot((cx - hx).toDouble(), (cy - hy).toDouble()).toFloat()
                if (dToHeart < 10f) continue
                val danger = dangerAt(cx, cy, dangers)
                zones.add(SafeZone(cx, cy, danger))
            }
        }
        return zones.sortedBy { it.danger }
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

    /** Limita una posición dentro de los bordes de la arena. */
    fun clampToArena(
        x: Float, y: Float, left: Float, top: Float, right: Float, bottom: Float
    ): FloatArray {
        return floatArrayOf(
            x.coerceIn(left, right),
            y.coerceIn(top, bottom)
        )
    }

    /**
     * Estima el tiempo hasta colisión para un corazón en modo gravedad.
     * En modo gravedad, el corazón cae continuamente, por lo que el horizonte
     * efectivo se reduce.
     */
    fun predictWithGravity(
        dx: Float, dy: Float, vx: Float, vy: Float,
        hx: Float, hy: Float, gravityVy: Float = 1f,
        mode: HeartMode = HeartMode.NORMAL
    ): Threat {
        var minDist = Float.MAX_VALUE
        var impact: Int? = null
        val heartVy = when (mode) {
            HeartMode.GRAVITY_DOWN, HeartMode.GRAVITY_RIGHT, HeartMode.GRAVITY_UP, HeartMode.GRAVITY_LEFT -> gravityVy
            else -> 0f
        }
        for (t in 0..HORIZON_FRAMES) {
            val px = hx
            val py = hy + heartVy * t
            val ex = dx + vx * t
            val ey = dy + vy * t
            val d = hypot((ex - px).toDouble(), (ey - py).toDouble()).toFloat()
            if (d < minDist) minDist = d
            if (d <= HEART_RADIUS + HAZARD_RADIUS && impact == null) impact = t
        }
        val urgency = if (impact != null) {
            1.0f - (impact / HORIZON_FRAMES.toFloat())
        } else {
            minDist.coerceIn(0f, 200f) / 200f
        }
        return Threat(dx, dy, vx, vy, impact, minDist, "gravity-danger", urgency)
    }
}
