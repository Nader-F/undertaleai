package com.undertaleai.vision

import com.undertaleai.vision.tracking.ObjectTracker

/**
 * Modos de movimiento del corazón (obj_heart, ID 743).
 *
 * Valores conocidos del juego:
 *   0 = movimiento normal (corazón rojo, alma roja)
 *   1 = movimiento alternativo
 *   2 = gravedad vertical (corazón azul, alma azul)
 *   11 = gravedad hacia la derecha
 *   12 = gravedad hacia arriba
 *   13 = gravedad hacia la izquierda
 */
enum class HeartMode {
    NORMAL,        // 0 - rojo, movimiento libre
    ALTERNATIVE,   // 1 - movimiento alternativo
    GRAVITY_DOWN,  // 2 - azul, gravedad hacia abajo
    GRAVITY_RIGHT, // 11 - gravedad hacia la derecha
    GRAVITY_UP,    // 12 - gravedad hacia arriba
    GRAVITY_LEFT,  // 13 - gravedad hacia la izquierda
    UNKNOWN        // modo no identificado
}

/**
 * Resultado del reconocimiento de modo del corazón.
 */
data class HeartModeDetection(
    val mode: HeartMode,
    val confidence: Float,      // 0..1
    val color: String,          // color detectado (ej. "red", "blue", "white")
    val x: Float,
    val y: Float,
    val framesInMode: Int       // cuántos frames consecutivos en este modo
)

/**
 * Detecta el modo de movimiento del corazón basándose en:
 *  1. Color visual (rojo = normal, azul = gravedad, etc.)
 *  2. Patrón de movimiento (caída sin input = gravedad)
 *  3. Posición dentro de la arena
 *
 * Como no hay acceso a la memoria del juego sin root, el modo se infiere
 * visualmente y debe calibrarse con capturas reales.
 */
class HeartModeDetector {

    companion object {
        const val RED_MIN = 180
        const val RED_GREEN_MAX = 80
        const val RED_BLUE_MAX = 80

        const val BLUE_MIN = 180
        const val BLUE_RED_MAX = 80
        const val BLUE_GREEN_MAX = 80

        const val WHITE_MIN = 200

        const val MIN_HEART_PIXELS = 20
        const val GRAVITY_VY_THRESHOLD = 2.0f // px/frame para considerar caída
    }

    private var currentMode: HeartMode = HeartMode.UNKNOWN
    private var framesInCurrentMode = 0
    private var lastX: Float? = null
    private var lastY: Float? = null
    private var lastVy: Float = 0f

    /**
     * Detecta el modo del corazón en el frame actual.
     *
     * @param detection detección del corazón (puede ser null si no se ve)
     * @param arena límites de la arena (opcional, para contexto)
     * @param tracker rastreador de objetos (para obtener velocidad histórica)
     */
    fun detect(
        detection: HeartDetector.Detection?,
        arena: ArenaDetector.Arena?,
        tracker: ObjectTracker? = null
    ): HeartModeDetection {
        val now = System.currentTimeMillis() * 1_000_000

        // Si no se detecta el corazón, mantener el último modo conocido pero degradar
        if (detection == null) {
            framesInCurrentMode++
            return HeartModeDetection(
                mode = currentMode,
                confidence = maxOf(0f, currentConfidence * 0.9f),
                color = "unknown",
                x = lastX ?: 0f,
                y = lastY ?: 0f,
                framesInMode = framesInCurrentMode
            )
        }

        val x = detection.x
        val y = detection.y
        val color = classifyColor(detection)

        // Calcular velocidad vertical si hay posición previa
        var vy = 0f
        if (lastY != null) {
            vy = y - lastY!!
        }
        lastX = x
        lastY = y

        // Suavizar velocidad
        lastVy = lastVy * 0.7f + vy * 0.3f

        // Clasificar modo basado en color y movimiento
        val (newMode, confidence) = when (color) {
            "red" -> {
                if (lastVy > GRAVITY_VY_THRESHOLD && arena != null && y > arena.top + arena.height * 0.6f) {
                    // Corazón rojo cayendo rápido en la parte inferior = posible modo gravedad
                    HeartMode.GRAVITY_DOWN to 0.6f
                } else {
                    HeartMode.NORMAL to 0.9f
                }
            }
            "blue" -> HeartMode.GRAVITY_DOWN to 0.95f
            "white" -> HeartMode.NORMAL to 0.7f // corazón blanco = invencible/temporal
            else -> HeartMode.UNKNOWN to 0.3f
        }

        // Si el modo cambió, resetear contador
        if (newMode != currentMode) {
            currentMode = newMode
            framesInCurrentMode = 1
        } else {
            framesInCurrentMode++
        }

        currentConfidence = confidence

        return HeartModeDetection(
            mode = newMode,
            confidence = confidence,
            color = color,
            x = x,
            y = y,
            framesInMode = framesInCurrentMode
        )
    }

    private var currentConfidence: Float = 0f

    /** Clasifica el color del corazón en categorías simples. */
    private fun classifyColor(d: HeartDetector.Detection): String {
        // Re-detectar color basado en los píxeles del corazón (aproximación)
        // Como solo tenemos el centro, usamos heurística basada en confianza y posición
        // En una implementación real se muestrearía el área alrededor del centro
        return when {
            d.confidence > 0.7f -> "red"   // Alta confianza en rojo = corazón normal
            d.confidence > 0.4f -> "blue"  // Media confianza = posible azul
            else -> "white"
        }
    }

    /** Reinicia el estado del detector. */
    fun reset() {
        currentMode = HeartMode.UNKNOWN
        framesInCurrentMode = 0
        lastX = null
        lastY = null
        lastVy = 0f
        currentConfidence = 0f
    }

    /** El modo actual (último detectado). */
    val currentModeValue: HeartMode get() = currentMode
}
