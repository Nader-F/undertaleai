package com.undertaleai.vision

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min

/**
 * Detector del área de combate (arena) de Undertale.
 *
 * Heurística ligera sobre el bitmap de captura: busca un rectángulo delimitado por bordes
 * oscuros. Los umbrales son calibrables.
 */
class ArenaDetector {

    data class Arena(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val confidence: Float
    ) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
    }

    // Umbrales calibrables
    var edgeThreshold: Int = 40
    var minWidth: Int = 100
    var minHeight: Int = 60

    /**
     * Detecta la arena en [bitmap].
     * Estrategia: busca filas y columnas con muchos píxeles oscuros (bordes del rectángulo).
     */
    fun detect(bitmap: Bitmap): Arena? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val lum = FloatArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            lum[i] = (r * 0.299f + g * 0.587f + b * 0.114f)
        }

        val darkRows = IntArray(h)
        val darkCols = IntArray(w)
        for (y in 0 until h) {
            var rowCount = 0
            for (x in 0 until w) {
                if (lum[y * w + x] < edgeThreshold) {
                    rowCount++
                    darkCols[x]++
                }
            }
            darkRows[y] = rowCount
        }

        val topRow = findEdgeLine(darkRows, w * 0.3f)
        val bottomRow = findEdgeLineFromBottom(darkRows, w * 0.3f)
        if (topRow == -1 || bottomRow == -1 || bottomRow - topRow < minHeight) return null

        val leftCol = findEdgeLine(darkCols, h * 0.3f)
        val rightCol = findEdgeLineFromBottom(darkCols, h * 0.3f)
        if (leftCol == -1 || rightCol == -1 || rightCol - leftCol < minWidth) return null

        val confidence = computeConfidence(darkRows, darkCols, topRow, bottomRow, leftCol, rightCol)
        return Arena(leftCol, topRow, rightCol, bottomRow, confidence)
    }

    private fun findEdgeLine(counts: IntArray, threshold: Float): Int {
        for (i in counts.indices) if (counts[i] >= threshold) return i
        return -1
    }

    private fun findEdgeLineFromBottom(counts: IntArray, threshold: Float): Int {
        for (i in counts.indices.reversed()) if (counts[i] >= threshold) return i
        return -1
    }

    private fun computeConfidence(
        darkRows: IntArray, darkCols: IntArray, top: Int, bottom: Int, left: Int, right: Int
    ): Float {
        var strongEdges = 0
        var total = 0
        for (y in top..bottom.coerceAtMost(darkRows.lastIndex)) {
            total++
            if (darkRows[y] >= darkRows.size * 0.2f) strongEdges++
        }
        for (x in left..right.coerceAtMost(darkCols.lastIndex)) {
            total++
            if (darkCols[x] >= darkCols.size * 0.2f) strongEdges++
        }
        return if (total == 0) 0f else strongEdges.toFloat() / total
    }
}
