package com.undertaleai.core.telemetry

import android.graphics.Bitmap

/**
 * Decodificador del paquete de telemetría UAI.
 *
 * El paquete se dibuja "in-band" en la pantalla del juego (uai_draw.gml):
 *  - Celdas de 3x3 píxeles, 213 columnas por fila.
 *  - Cada palabra de 16 bits ocupa 8 celdas; cada celda codifica 2 bits (0..3).
 *  - Nivel de gris = lv * 85  (0, 85, 170, 255).
 *
 * Este decodificador NO depende de OpenCV ni de Pillow: trabaja con un array ARGB.
 * La lógica pura (decodePixels) es utilizable en tests JVM sin Android.
 */
class UaiDecoder {

    companion object {
        const val CELL = 3
        const val COLS = 213
        const val HDR = 25
        const val MAX_HAZARDS = 32
        const val MAGIC = 0xA5C3
        const val VERSION = 1
    }

    /** Decodifica desde un Bitmap (captura real). */
    fun decode(bitmap: Bitmap): UaiPacket? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        return decodePixels(pixels, w, h)
    }

    /** Decodifica desde un array ARGB, detectando el origen del paquete. */
    fun decodePixels(pixels: IntArray, width: Int, height: Int): UaiPacket? {
        val origin = detectOrigin(pixels, width, height) ?: return null
        return decodePixels(pixels, width, height, origin.first, origin.second)
    }

    /** Decodifica desde un array ARGB con origen explícito (ox, oy). */
    fun decodePixels(pixels: IntArray, width: Int, height: Int, ox: Int, oy: Int): UaiPacket? {
        val cells = readCells(pixels, width, height, ox, oy)
        if (cells.size < HDR * 8) return null

        val words = IntArray(cells.size / 8)
        for (i in words.indices) {
            var v = 0
            for (j in 0 until 8) v = (v shl 2) or cells[i * 8 + j]
            words[i] = v
        }
        // La última fila puede contener celdas vacías que generan palabras extra.
        // Se trunca al número esperado según hazardCount (si el magic es válido).
        if (words.size > HDR && (words[0] and 0xFFFF) == MAGIC) {
            val hcount = words[1] and 0xFF
            val needed = HDR + 7 * hcount
            if (needed in HDR..words.size) return parse(words.copyOf(needed))
        }
        return parse(words)
    }

    /** Lee todas las celdas (lv 0..3) en orden secuencial fila por fila. */
    private fun readCells(pixels: IntArray, width: Int, height: Int, ox: Int, oy: Int): List<Int> {
        val cells = ArrayList<Int>()
        var lastContentRow = -1
        var row = 0
        while (true) {
            val py = oy + row * CELL
            if (py + CELL > height) break
            var rowHasContent = false
            for (col in 0 until COLS) {
                val px = ox + col * CELL
                if (px + CELL > width) break
                val lv = cellLevel(pixels, width, px, py)
                cells.add(lv)
                if (lv != 0) rowHasContent = true
            }
            if (rowHasContent) lastContentRow = row
            row++
        }
        // Trunca tras la última fila con contenido (evita words extra vacías).
        val keep = (lastContentRow + 1) * COLS
        return if (keep in 1 until cells.size) cells.subList(0, keep) else cells
    }

    /** Nivel 0..3 de una celda 3x3 (promedio de luminancia). */
    private fun cellLevel(pixels: IntArray, width: Int, px: Int, py: Int): Int {
        var sum = 0
        for (dy in 0 until CELL) {
            val base = (py + dy) * width + px
            for (dx in 0 until CELL) {
                val c = pixels[base + dx]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                sum += (r + g + b) / 3
            }
        }
        val avg = sum / 9
        return ((avg + 42) / 85).coerceIn(0, 3)
    }

    /** Busca el primer píxel no-negro (origen del paquete). */
    private fun detectOrigin(pixels: IntArray, width: Int, height: Int): Pair<Int, Int>? {
        for (y in 0 until height) {
            for (x in 0 until width) {
                val c = pixels[y * width + x]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                if (r + g + b > 60) return x to y
            }
        }
        return null
    }

    /** Valida y parsea las palabras en un [UaiPacket]. Devuelve null si el paquete es inválido. */
    fun parse(words: IntArray): UaiPacket? {
        if (words.size < HDR) return null
        if ((words[0] and 0xFFFF) != MAGIC) return null
        val version = (words[1] ushr 8) and 0xFF
        val hazardCount = words[1] and 0xFF
        if (version != VERSION) return null
        if (hazardCount > MAX_HAZARDS) return null
        val needed = HDR + 7 * hazardCount
        if (words.size < needed) return null
        if (!Crc16.isValid(words)) return null

        val header = UaiHeader(
            magic = words[0] and 0xFFFF,
            version = version,
            hazardCount = hazardCount,
            frame = words[2] and 0xFFFF,
            room = un16(words[3]),
            mnFight = un16(words[4]),
            myFight = un16(words[5]),
            bmEnUno = un16(words[6]),
            hp = un16(words[7]),
            maxHp = un16(words[8]),
            km = un16(words[9]),
            invc = un16(words[10]),
            x = un16(words[11]) / 4f,
            y = un16(words[12]) / 4f,
            hspeed = un16(words[13]) / 64f,
            vspeed = un16(words[14]) / 64f,
            movement = un16(words[15]),
            jumpStage = un16(words[16]),
            keys = words[17] and 0xFFFF,
            sp = un16(words[18]) / 16f,
            border = floatArrayOf(
                un16(words[19]).toFloat(),
                un16(words[20]).toFloat(),
                un16(words[21]).toFloat(),
                un16(words[22]).toFloat()
            ),
            turnTimer = un16(words[23])
        )

        val hazards = ArrayList<UaiHazard>(hazardCount)
        for (k in 0 until hazardCount) {
            val b = HDR + 7 * k
            val w0 = words[b] and 0xFFFF
            hazards.add(
                UaiHazard(
                    cls = w0 and 0xFF,
                    type = (w0 ushr 8) and 0xFF,
                    x = un16(words[b + 1]) / 4f,
                    y = un16(words[b + 2]) / 4f,
                    vx = un16(words[b + 3]) / 64f,
                    vy = un16(words[b + 4]) / 64f,
                    e1 = un16(words[b + 5]),
                    e2 = un16(words[b + 6])
                )
            )
        }
        return UaiPacket(header, hazards, words.copyOf(needed))
    }

    private fun un16(w: Int): Int = if (w >= 32768) w - 65536 else w
}
