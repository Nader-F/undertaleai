package com.undertaleai.vision

import android.graphics.Bitmap
import com.undertaleai.performance.GlobalPrimitiveArrays
import com.undertaleai.vision.ArenaDetector
import kotlin.math.max
import kotlin.math.min

/**
 * Detector de huesos (obj_bone*) por visión ligera.
 *
 * Los huesos aparecen como segmentos blancos y delgados, horizontales o verticales.
 * Esta implementación busca agrupaciones de píxeles muy brillantes con proporción
 * de aspecto alargada. Es una heurística inicial que debe calibrarse con capturas reales.
 *
 * Optimizaciones:
 *  - ROI basado en arena: solo escanea dentro de la arena + margen
 *  - Reutilización de arrays via pool
 *  - Tile-based scanning para frames grandes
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

    /** Detecta huesos en todo el bitmap (compatibilidad) */
    fun detect(bitmap: Bitmap): List<Bone> {
        return detect(bitmap, arena = null)
    }

    /** Detecta huesos solo en la región de la arena + margen */
    fun detect(bitmap: Bitmap, arena: ArenaDetector.Arena?): List<Bone> {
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
        val brightArray = GlobalPrimitiveArrays.instance.acquireIntArray(w * h) // usar int como boolean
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

            val bones = ArrayList<Bone>()

            for (y in startY until endY) {
                val rowOffset = y * w
                for (x in startX until endX) {
                    val idx = rowOffset + x
                    if (brightArray[idx] == 0 || visitedArray[idx] == 1) continue
                    val cluster = VisionUtils.floodFillInt(brightArray, visitedArray, w, h, x, y, startX, endX, startY, endY)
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
        } finally {
            GlobalPrimitiveArrays.instance.releaseIntArray(pixelArray)
            GlobalPrimitiveArrays.instance.releaseIntArray(brightArray)
            GlobalPrimitiveArrays.instance.releaseIntArray(visitedArray)
        }
    }
}
