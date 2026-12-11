package com.undertaleai.vision

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min

/**
 * Detector de Gaster Blasters por visión ligera.
 *
 * Un Gaster Blaster tiene una calavera (forma ovalada clara) y un rayo (línea blanca/amarilla
 * que sale de la boca en una dirección). Esta implementación busca agrupaciones brillantes
 * grandes (calavera) y las asocia con segmentos brillantes alargados cercanos (rayo).
 * Es una heurística inicial que debe calibrarse con capturas reales.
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

    fun detect(bitmap: Bitmap): List<Blaster> {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val bright = BooleanArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            bright[i] = (r >= brightThreshold && g >= brightThreshold && b >= brightThreshold)
        }

        val visited = BooleanArray(w * h)
        val blasters = ArrayList<Blaster>()

        for (y in 0 until h) {
            for (x in 0 until w) {
                if (!bright[y * w + x] || visited[y * w + x]) continue
                val cluster = VisionUtils.floodFill(bright, visited, w, h, x, y)
                if (cluster.size < minSkullArea) continue
                val bbox = VisionUtils.boundingBox(cluster, w)
                val area = bbox.width * bbox.height
                val fillRatio = cluster.size.toFloat() / area
                if (fillRatio < 0.3f) continue
                val cx = bbox.centerX
                val cy = bbox.centerY
                val rayAngle = findRayAngle(bright, w, h, bbox)
                val confidence = (cluster.size.coerceAtMost(2000).toFloat() / 2000f)
                blasters.add(Blaster(cx, cy, bbox.width.toFloat(), bbox.height.toFloat(), rayAngle, confidence))
            }
        }
        return blasters
    }

    private fun findRayAngle(bright: BooleanArray, w: Int, h: Int, bbox: VisionUtils.IntRect): Float {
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
                if (bright[cy * w + cx]) count++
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
