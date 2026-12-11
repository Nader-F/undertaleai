package com.undertaleai.capture

/**
 * Un fotograma capturado con su metadato de tiempo (para medir FPS y latencia).
 */
data class CaptureFrame(
    val bitmap: android.graphics.Bitmap,
    val width: Int,
    val height: Int,
    /** Marca de tiempo de captura (SystemClock.elapsedRealtimeNanos). */
    val captureTimeNanos: Long,
    /** Tiempo que tardó el pipeline en entregar el frame (nanosegundos). */
    val latencyNanos: Long
)
