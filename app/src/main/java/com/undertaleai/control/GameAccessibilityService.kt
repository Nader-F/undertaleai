package com.undertaleai.control

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Servicio de accesibilidad para controlar el juego sin root.
 *
 * Usa dispatchGesture (API 24+) para simular gestos táctiles.
 * Undertale en Android se controla con la cruceta táctil o deslizando el dedo.
 * La viabilidad real (si Undertale recibe estos gestos) debe verificarse en dispositivo.
 */
class GameAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: GameAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    /** Toque simple en (x, y). */
    fun tap(x: Float, y: Float, duration: Long = 50): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    /** Deslizamiento de (x1,y1) a (x2,y2). */
    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, duration: Long = 100): Boolean {
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val stroke = GestureDescription.StrokeDescription(path, 0, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }
}
