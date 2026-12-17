package com.undertaleai.vision

/**
 * Utilidades compartidas de procesamiento de imagen para detectores visuales.
 * Evita duplicar código de floodFill y boundingBox entre detectores.
 */
object VisionUtils {

    /**
     * Resultado de bounding box calculado sobre una lista de puntos.
     */
    data class IntRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
        val centerX: Float get() = (left + right) / 2f
        val centerY: Float get() = (top + bottom) / 2f
    }

    /**
     * Expande un cluster de píxeles conectados (8-conectividad) desde (sx, sy).
     * Devuelve todos los píxeles del cluster y los marca como visitados.
     * Versión para BooleanArray (compatibilidad).
     */
    fun floodFill(
        bright: BooleanArray, visited: BooleanArray, w: Int, h: Int, sx: Int, sy: Int
    ): List<IntArray> {
        val result = ArrayList<IntArray>()
        val stack = ArrayList<IntArray>()
        stack.add(intArrayOf(sx, sy))
        visited[sy * w + sx] = true
        while (stack.isNotEmpty()) {
            val p = stack.removeAt(stack.lastIndex)
            val cx = p[0]; val cy = p[1]
            result.add(p)
            for (dy in -1..1) for (dx in -1..1) {
                val nx = cx + dx; val ny = cy + dy
                if (nx in 0 until w && ny in 0 until h) {
                    val idx = ny * w + nx
                    if (!visited[idx] && bright[idx]) {
                        visited[idx] = true
                        stack.add(intArrayOf(nx, ny))
                    }
                }
            }
        }
        return result
    }

    /**
     * Expande un cluster de píxeles conectados (8-conectividad) desde (sx, sy).
     * Versión optimizada para IntArray (0/1) con límites de región.
     * Evita asignaciones de arrays temporales.
     */
    fun floodFillInt(
        bright: IntArray, visited: IntArray, w: Int, h: Int,
        sx: Int, sy: Int,
        minX: Int, maxX: Int, minY: Int, maxY: Int
    ): List<IntArray> {
        val result = ArrayList<IntArray>()
        val stack = ArrayList<IntArray>()
        stack.add(intArrayOf(sx, sy))
        visited[sy * w + sx] = 1
        while (stack.isNotEmpty()) {
            val p = stack.removeAt(stack.lastIndex)
            val cx = p[0]; val cy = p[1]
            result.add(p)
            for (dy in -1..1) for (dx in -1..1) {
                val nx = cx + dx; val ny = cy + dy
                if (nx in minX until maxX && ny in minY until maxY) {
                    val idx = ny * w + nx
                    if (visited[idx] == 0 && bright[idx] == 1) {
                        visited[idx] = 1
                        stack.add(intArrayOf(nx, ny))
                    }
                }
            }
        }
        return result
    }

    /** Calcula el bounding box de una lista de puntos [x, y]. */
    fun boundingBox(points: List<IntArray>, w: Int): IntRect {
        var minX = Int.MAX_VALUE; var minY = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE; var maxY = Int.MIN_VALUE
        for (p in points) {
            minX = minOf(minX, p[0]); maxX = maxOf(maxX, p[0])
            minY = minOf(minY, p[1]); maxY = maxOf(maxY, p[1])
        }
        return IntRect(minX, minY, maxX + 1, maxY + 1)
    }

    /** Luminancia percibida de un color RGB. */
    fun luminance(r: Int, g: Int, b: Int): Float =
        (r * 0.299f + g * 0.587f + b * 0.114f)

    /** Extrae componentes RGB de un int ARGB. */
    fun rgbOf(color: Int): IntArray =
        intArrayOf((color ushr 16) and 0xFF, (color ushr 8) and 0xFF, color and 0xFF)
}
