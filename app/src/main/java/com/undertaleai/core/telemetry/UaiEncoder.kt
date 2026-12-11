package com.undertaleai.core.telemetry

import android.graphics.Bitmap

/**
 * Codificador de referencia del paquete UAI (para pruebas sintéticas y depuración).
 * Replica uai_codec.py / uai_draw.gml: construye las palabras y las renderiza a píxeles.
 * No se usa en producción (el juego dibuja el paquete); sirve para probar el decodificador.
 */
class UaiEncoder {

    companion object {
        const val CELL = 3
        const val COLS = 213
        const val HDR = 25
    }

    /** Construye las palabras del paquete a partir de un header y peligros. */
    fun buildWords(
        frame: Int,
        room: Int,
        mnFight: Int,
        myFight: Int,
        bmEnUno: Int,
        hp: Int,
        maxHp: Int,
        km: Int,
        invc: Int,
        x: Float,
        y: Float,
        hspeed: Float,
        vspeed: Float,
        movement: Int,
        jumpStage: Int,
        keys: Int,
        sp: Float,
        border: FloatArray,
        turnTimer: Int,
        hazards: List<UaiHazard>
    ): IntArray {
        val hz = hazards.take(UaiDecoder.MAX_HAZARDS)
        val w = IntArray(HDR + 7 * hz.size)
        w[0] = UaiDecoder.MAGIC
        w[1] = ((UaiDecoder.VERSION shl 8) or hz.size) and 0xFFFF
        w[2] = frame and 0xFFFF
        w[3] = s16(room.toFloat())
        w[4] = s16(mnFight.toFloat())
        w[5] = s16(myFight.toFloat())
        w[6] = s16(bmEnUno * 10f)
        w[7] = s16(hp.toFloat())
        w[8] = s16(maxHp.toFloat())
        w[9] = s16(km.toFloat())
        w[10] = s16(invc.toFloat())
        w[11] = s16(x * 4f)
        w[12] = s16(y * 4f)
        w[13] = s16(hspeed * 64f)
        w[14] = s16(vspeed * 64f)
        w[15] = s16(movement.toFloat())
        w[16] = s16(jumpStage.toFloat())
        w[17] = keys and 0xFFFF
        w[18] = s16(sp * 16f)
        for (i in 0 until 4) w[19 + i] = s16(border[i])
        w[23] = s16(turnTimer.toFloat())
        for (k in hz.indices) {
            val b = HDR + 7 * k
            val h = hz[k]
            w[b] = ((h.cls and 0xFF) or ((h.type and 0xFF) shl 8)) and 0xFFFF
            w[b + 1] = s16(h.x * 4f)
            w[b + 2] = s16(h.y * 4f)
            w[b + 3] = s16(h.vx * 64f)
            w[b + 4] = s16(h.vy * 64f)
            w[b + 5] = s16(h.e1.toFloat())
            w[b + 6] = s16(h.e2.toFloat())
        }
        w[Crc16.CRC_INDEX] = Crc16.compute(w)
        return w
    }

    /** Renderiza las palabras a un array ARGB (fondo negro). */
    fun render(words: IntArray, width: Int = 640, height: Int = 480, ox: Int = 0, oy: Int = 0): IntArray {
        val pixels = IntArray(width * height) // todo negro (0)
        val cells = words.size * 8
        val rows = (cells + COLS - 1) / COLS
        for (i in words.indices) {
            val v = words[i] and 0xFFFF
            for (j in 0 until 8) {
                val lv = (v ushr (14 - 2 * j)) and 3
                if (lv == 0) continue
                val c = i * 8 + j
                val px = ox + (c % COLS) * CELL
                val py = oy + (c / COLS) * CELL
                val g = lv * 85
                val color = (0xFF shl 24) or (g shl 16) or (g shl 8) or g
                for (dy in 0 until CELL) {
                    val base = (py + dy) * width + px
                    for (dx in 0 until CELL) {
                        val idx = base + dx
                        if (idx in pixels.indices) pixels[idx] = color
                    }
                }
            }
        }
        return pixels
    }

    /** Renderiza a un Bitmap (requiere Android). */
    fun renderToBitmap(words: IntArray, width: Int = 640, height: Int = 480): Bitmap {
        val pixels = render(words, width, height)
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun s16(v: Float): Int {
        var i = Math.round(v)
        i = i.coerceIn(-32768f, 32767f)
        return i.toInt() and 0xFFFF
    }
}
