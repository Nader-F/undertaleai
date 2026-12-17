package com.undertaleai.vision

import android.graphics.Bitmap
import com.undertaleai.performance.GlobalPrimitiveArrays
import com.undertaleai.vision.ArenaDetector
import kotlin.math.max
import kotlin.math.min

/**
 * Detector de Gaster Blasters por visión ligera.
 *
 * Un Gaster Blaster tiene una calavera (forma ovalada clara) y un rayo (línea blanca/amarilla
 * que sale de la boca en una dirección). Esta implementación busca agrupaciones brillantes
 * grandes (calavera) y las asocia con segmentos brillantes alargados cercanos (rayo).
 * Es una heurística inicial que debe calibrarse con capturas reales.
 *
 * Optimizaciones:
 *  - ROI basado en arena: solo escanea dentro de la arena + margen
 *  - Reutilización de arrays via pool
 */
class GasterBlasterDetector {

    data class Blaster(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val rayAngle: Float, // dirección del rayo en grados (0 = derecha)
        val confidence: Float
    )

    // Umbrales calibrables
    var brightThreshold: Int = 180
    var minSkullArea: Int = 200

    /** Detecta blasters en todo el bitmap (compatibilidad) */
    fun detect(bitmap: Bitmap): List<Blaster> {
        return detect(bitmap, arena = null)
    }

    /** Detecta blasters solo en la región de la arena + margen */
    fun detect(bitmap: Bitmap, arena: ArenaDetector.Arena?): List<Blaster> {
        val w = bitmap.width
        val h = bitmap.height

        // Determinar región de búsqueda
        val scanRegion: IntArray
        if (arena != null) {
            val margin = 50
            scanRegion = intArrayOf(
                (arena.left - margin).coerceIn(0, w - 1),
                (arena.right + margin).coerceIn(1, w),
                (arena.top - margin).coerceIn(0, h - 1),
                (arena.bottom + margin).coerceIn(1, h)
            )
        } else {
            scanRegion = intArrayOf(0, w, 0, h)
        }

        val startX = scanRegion[0]
        val endX = scanRegion[1]
        val startY = scanRegion[2]
        val endY = scanRegion[3]

        val regionW = endX - startX
        val regionH = endY - startY
        if (regionW <= 0 || regionH <= 0) return emptyList()

        // Reutilizar arrays del pool
        val pixelArray = GlobalPrimitiveArrays.instance.acquireIntArray(w * h)
        val brightArray = GlobalPrimitiveArrays.instance.acquireIntArray(w * h)
        val visitedArray = GlobalPrimitiveArrays.instance.acquireIntArray(w * h)

        try {
            bitmap.getPixels(pixelArray, 0, w, 0, 0, w, h)

            // Calcular píxeles brillantes solo en la región
            for (y in startY until endY) {
                val rowOffset = y * w
                for (x in startX until endX) {
                    val c = pixelArray[rowOffset + x]
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    brightArray[rowOffset + x] = if (r >= brightThreshold && g >= brightThreshold && b >= brightThreshold) 1 else 0
                }
            }

            val blasters = ArrayList<Blaster>()

            for (y in startY until endY) {
                val rowOffset = y * w
                for (x in startX until endX) {
                    val idx = rowOffset + x
                    if (brightArray[idx] == 0 || visitedArray[idx] == 1) continue
                    val cluster = VisionUtils.floodFillInt(brightArray, visitedArray, w, h, x, y, startX, endX, startY, endY)
                    if (cluster.size < minSkullArea) continue
                    val bbox = VisionUtils.boundingBox(cluster, w)
                    val area = bbox.width * bbox.height
                    val fillRatio = cluster.size.toFloat() / area
                    if (fillRatio < 0.3f) continue
                    val cx = bbox.centerX
                    val cy = bbox.centerY
                    val rayAngle = findRayAngle(brightArray, w, h, bbox)
                    val confidence = (cluster.size.coerceAtMost(2000).toFloat() / 2000f)
                    blasters.add(Blaster(cx, cy, bbox.width.toFloat(), bbox.height.toFloat(), rayAngle, confidence))
                }
            }
            return blasters
        } finally {
            GlobalPrimitiveArrays.instance.releaseIntArray(pixelArray)
            GlobalPrimitiveArrays.instance.releaseIntArray(brightArray)
            GlobalPrimitiveArrays.instance.releaseIntArray(visitedArray)
        }
    }

    private fun findRayAngle(bright: IntArray, w: Int, h: Int, bbox: VisionUtils.IntRect): Float {
        val directions = listOf(
            0f to Pair(1, 0),
            90f to Pair(0, 1),
            180f to Pair(-1, 0),
            270f to Pair(0, -1)
        )
        var bestAngle = 0f
        var bestCount = 0
        for (direction in directions) {
            val angle = direction.first
            val dx = direction.second.first
            val dy = direction.second.second
            var count = 0
            var sx = bbox.left; var sy = bbox.top
            if (dx > 0) sx = bbox.right else if (dx < 0) sx = bbox.left
            if (dy > 0) sy = bbox.bottom else if (dy < 0) sy = bbox.top
            var cx = sx; var cy = sy
            while (cx in 0 until w && cy in 0 until h) {
                if (bright[cy * w + cx] == 1) count++
                cx += dx; cy += dy
            }
            if (count > bestCount) {
                bestCount = count
                bestAngle = angle
            }
        }
        return bestAngle
    }
}
