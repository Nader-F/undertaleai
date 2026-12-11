package com.undertaleai.vision

import android.graphics.Bitmap

/**
 * Detector visual del corazón (obj_heart 743) por umbral de color rojo.
 * Procesamiento ligero sobre el bitmap de captura (sin OpenCV).
 *
 * Los umbrales son calibrables mediante [setCalibration] o propiedades públicas.
 */
class HeartDetector {

    data class Detection(
        val x: Float,
        val y: Float,
        val confidence: Float,
        val pixels: Int
    )

    // Umbrales calibrables (valores por defecto para corazón rojo intenso)
    var redMin: Int = 180
    var greenMax: Int = 80
    var blueMax: Int = 80
    var minPixels: Int = 20

    /** Detecta el corazón en [bitmap]. Devuelve null si no se encuentra. */
    fun detect(bitmap: Bitmap): Detection? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var sumX = 0L
        var sumY = 0L
        var count = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = pixels[y * w + x]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                if (r >= redMin && g <= greenMax && b <= blueMax) {
                    sumX += x
                    sumY += y
                    count++
                }
            }
        }
        if (count < minPixels) return null
        val cx = sumX.toFloat() / count
        val cy = sumY.toFloat() / count
        val confidence = (count.coerceAtMost(100) / 100f)
        return Detection(cx, cy, confidence, count)
    }
}
