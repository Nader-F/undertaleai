package com.undertaleai.control

/**
 * Controlador de alto nivel del corazón.
 *
 * Traduce decisiones de movimiento (dirección) a gestos del AccessibilityService.
 * Incluye calibración de la posición de la cruceta táctil, que debe ajustarse tras
 * verificar en dispositivo real.
 */
class GameController {

    enum class Direction { NONE, UP, DOWN, LEFT, RIGHT }

    private val service: GameAccessibilityService? get() = GameAccessibilityService.instance

    /** Centro estimado de la cruceta táctil (ajustar tras verificar en dispositivo). */
    var dpadCenterX: Float = 540f
    var dpadCenterY: Float = 1900f
    var dpadRadius: Float = 120f

    /** Duración del gesto en milisegundos. */
    var gestureDurationMs: Long = 80

    /** Última dirección enviada (para evitar repetir gestos idénticos). */
    var lastDirection: Direction = Direction.NONE
        private set

    /** Calibra la cruceta táctil a un centro y radio dados. */
    fun calibrate(centerX: Float, centerY: Float, radius: Float) {
        dpadCenterX = centerX
        dpadCenterY = centerY
        dpadRadius = radius
    }

    /** Envía un movimiento al juego. Devuelve true si el gesto se despachó. */
    fun move(dir: Direction): Boolean {
        if (dir == lastDirection) return false // evitar repetir el mismo gesto
        val s = service ?: return false
        val ok = when (dir) {
            Direction.NONE -> false
            Direction.UP -> s.swipe(dpadCenterX, dpadCenterY, dpadCenterX, dpadCenterY - dpadRadius, gestureDurationMs)
            Direction.DOWN -> s.swipe(dpadCenterX, dpadCenterY, dpadCenterX, dpadCenterY + dpadRadius, gestureDurationMs)
            Direction.LEFT -> s.swipe(dpadCenterX, dpadCenterY, dpadCenterX - dpadRadius, dpadCenterY, gestureDurationMs)
            Direction.RIGHT -> s.swipe(dpadCenterX, dpadCenterY, dpadCenterX + dpadRadius, dpadCenterY, gestureDurationMs)
        }
        if (ok) lastDirection = dir
        return ok
    }

    /** Indica si el servicio de accesibilidad está disponible. */
    fun isServiceAvailable(): Boolean = service != null
}
