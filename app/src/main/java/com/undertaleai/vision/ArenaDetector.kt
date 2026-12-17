package com.undertaleai.vision

import android.graphics.Bitmap
import com.undertaleai.performance.GlobalPrimitiveArrays
import kotlin.math.max
import kotlin.math.min

/**
 * Detector del área de combate (arena) de Undertale.
 *
 * Heurística ligera sobre el bitmap de captura: busca un rectángulo delimitado por bordes
 * oscuros. Los umbrales son calibrables.
 *
 * Optimizaciones:
 *  - Caché de arena entre frames
 *  - Re-detección solo si confidence baja o cada N frames
 *  - Reutilización de arrays via pool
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
        val centerX: Float get() = (left + right) / 2f
        val centerY: Float get() = (top + bottom) / 2f
    }

    // Umbrales calibrables
    var edgeThreshold: Int = 40
    var minWidth: Int = 100
    var minHeight: Int = 60

    // Configuración de caché
    var recheckInterval: Int = 30 // re-detectar cada N frames
    var minConfidenceToKeep: Float = 0.3f // si confidence < esto, forzar re-detección

    // Estado interno
    private var cachedArena: Arena? = null
    private var framesSinceDetection: Int = 0

    /**
     * Detecta la arena en [bitmap].
     * Usa caché si confidence es alta y no ha pasado el intervalo.
     */
    fun detect(bitmap: Bitmap): Arena? {
        // Verificar si podemos usar caché
        if (cachedArena != null &&
            cachedArena!!.confidence >= minConfidenceToKeep &&
            framesSinceDetection < recheckInterval
        ) {
            framesSinceDetection++
            return cachedArena
        }

        // Necesita re-detección
        val arena = detectFull(bitmap)
        if (arena != null) {
            cachedArena = arena
            framesSinceDetection = 0
        }
        return arena
    }

    /** Detección completa sin caché */
    private fun detectFull(bitmap: Bitmap): Arena? {
        val w = bitmap.width
        val h = bitmap.height

        // Reutilizar arrays del pool
        val pixelArray = GlobalPrimitiveArrays.instance.acquireIntArray(w * h)
        val lumArray = GlobalPrimitiveArrays.instance.acquireFloatArray(w * h)
        val darkRows = GlobalPrimitiveArrays.instance.acquireIntArray(h)
        val darkCols = GlobalPrimitiveArrays.instance.acquireIntArray(w)

        try {
            bitmap.getPixels(pixelArray, 0, w, 0, 0, w, h)

            // Calcular luminancia
            for (i in pixelArray.indices) {
                val c = pixelArray[i]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                lumArray[i] = (r * 0.299f + g * 0.587f + b * 0.114f)
            }

            // Contar píxeles oscuros por fila y columna
            darkRows.fill(0)
            darkCols.fill(0)
            for (y in 0 until h) {
                var rowCount = 0
                val rowOffset = y * w
                for (x in 0 until w) {
                    if (lumArray[rowOffset + x] < edgeThreshold) {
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
        } finally {
            GlobalPrimitiveArrays.instance.releaseIntArray(pixelArray)
            GlobalPrimitiveArrays.instance.releaseFloatArray(lumArray)
            GlobalPrimitiveArrays.instance.releaseIntArray(darkRows)
            GlobalPrimitiveArrays.instance.releaseIntArray(darkCols)
        }
    }

    /** Fuerza re-detección en la próxima llamada */
    fun forceRedetect() {
        cachedArena = null
        framesSinceDetection = recheckInterval
    }

    /** Resetea el estado del detector */
    fun reset() {
        cachedArena = null
        framesSinceDetection = 0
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
