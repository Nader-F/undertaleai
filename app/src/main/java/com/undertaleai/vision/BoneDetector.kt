package com.undertaleai.vision

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min

/**
 * Detector de huesos (obj_bone*) por visión ligera.
 *
 * Los huesos aparecen como segmentos blancos y delgados, horizontales o verticales.
 * Esta implementación busca agrupaciones de píxeles muy brillantes con proporción
 * de aspecto alargada. Es una heurística inicial que debe calibrarse con capturas reales.
 */
class BoneDetector {

    data class Bone(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val angle: Float, // 0 = horizontal, 90 = vertical (aprox)
        val confidence: Float
    )

    // Umbrales calibrables
    var brightThreshold: Int = 200
    var minLength: Float = 30f

    fun detect(bitmap: Bitmap): List<Bone> {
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
        val bones = ArrayList<Bone>()

        for (y in 0 until h) {
            for (x in 0 until w) {
                if (!bright[y * w + x] || visited[y * w + x]) continue
                val cluster = VisionUtils.floodFill(bright, visited, w, h, x, y)
                if (cluster.size < 10) continue
                val bbox = VisionUtils.boundingBox(cluster, w)
                val len = maxOf(bbox.width.toFloat(), bbox.height.toFloat())
                if (len < minLength) continue
                val angle = if (bbox.width > bbox.height) 0f else 90f
                val confidence = (len.coerceAtMost(200f) / 200f)
                bones.add(Bone(
                    x = bbox.centerX,
                    y = bbox.centerY,
                    width = bbox.width.toFloat(),
                    height = bbox.height.toFloat(),
                    angle = angle,
                    confidence = confidence
                ))
            }
        }
        return bones
    }
}
