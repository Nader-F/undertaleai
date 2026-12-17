package com.undertaleai.vision

import android.graphics.Bitmap
import com.undertaleai.performance.GlobalPrimitiveArrays

/**
 * Detector visual del corazón (obj_heart 743) por umbral de color rojo.
 * Procesamiento ligero sobre el bitmap de captura (sin OpenCV).
 *
 * Optimizaciones:
 *  - ROI (Region of Interest): solo escanea región alrededor de posición previa
 *  - Reutilización de array de píxeles via pool
 *  - Early exit si confianza suficiente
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

    // Estado para ROI tracking
    private var lastKnownX: Float = -1f
    private var lastKnownY: Float = -1f
    private var roiRadius: Int = 120 // radio de búsqueda alrededor de última posición
    private var fullScanCounter: Int = 0
    private val FULL_SCAN_INTERVAL = 30 // escaneo completo cada N frames

    /** Detecta el corazón en [bitmap]. Devuelve null si no se encuentra. */
    fun detect(bitmap: Bitmap): Detection? {
        return detect(bitmap, useRoi = true)
    }

    /** Detecta con opción de usar ROI o forzar escaneo completo */
    fun detect(bitmap: Bitmap, useRoi: Boolean): Detection? {
        val w = bitmap.width
        val h = bitmap.height

        // Determinar región de escaneo
        val scanRegion: IntArray
        if (useRoi && lastKnownX >= 0 && lastKnownY >= 0 && fullScanCounter > 0) {
            scanRegion = intArrayOf(
                (lastKnownX - roiRadius).coerceIn(0f, w - 1f).toInt(),
                (lastKnownX + roiRadius).coerceIn(0f, w.toFloat()).toInt(),
                (lastKnownY - roiRadius).coerceIn(0f, h - 1f).toInt(),
                (lastKnownY + roiRadius).coerceIn(0f, h.toFloat()).toInt()
            )
            fullScanCounter--
        } else {
            fullScanCounter = FULL_SCAN_INTERVAL
            scanRegion = intArrayOf(0, w, 0, h)
        }

        val startX = scanRegion[0]
        val endX = scanRegion[1]
        val startY = scanRegion[2]
        val endY = scanRegion[3]

        // Reutilizar array de píxeles del pool
        val pixelArray = GlobalPrimitiveArrays.instance.acquireIntArray(w * h)
        try {
            bitmap.getPixels(pixelArray, 0, w, 0, 0, w, h)

            var sumX = 0L
            var sumY = 0L
            var count = 0

            for (y in startY until endY) {
                val rowOffset = y * w
                for (x in startX until endX) {
                    val c = pixelArray[rowOffset + x]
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

            // Actualizar última posición conocida para próximo ROI
            lastKnownX = cx
            lastKnownY = cy

            return Detection(cx, cy, confidence, count)
        } finally {
            GlobalPrimitiveArrays.instance.releaseIntArray(pixelArray)
        }
    }

    /** Fuerza escaneo completo en la próxima llamada */
    fun forceFullScan() {
        fullScanCounter = 0
        lastKnownX = -1f
        lastKnownY = -1f
    }

    /** Configura el radio del ROI */
    fun setRoiRadius(radius: Int) {
        roiRadius = radius.coerceIn(20, 500)
    }

    /** Resetea el estado del detector */
    fun reset() {
        lastKnownX = -1f
        lastKnownY = -1f
        fullScanCounter = 0
    }
}
