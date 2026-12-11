package com.undertaleai.core.telemetry

/**
 * CRC16-CCITT (polinomio 0x1021, init 0xFFFF) sobre las palabras de 16 bits del paquete UAI.
 *
 * Equivale exactamente al del códec de referencia (uai_codec.py) y a uai_draw.gml:
 *  - Se procesan todas las palabras salvo la que ocupa el índice [skipIndex] (el campo CRC, 24).
 *  - Cada palabra se procesa como dos bytes: primero el alto, luego el bajo.
 *  - El bit de desbordamiento (0x8000) decide si se aplica el polinomio.
 */
object Crc16 {

    const val POLY = 0x1021
    const val INIT = 0xFFFF
    const val CRC_INDEX = 24

    /** Calcula el CRC sobre [words], ignorando la palabra en [skipIndex]. */
    fun compute(words: IntArray, skipIndex: Int = CRC_INDEX): Int {
        var crc = INIT
        for (i in words.indices) {
            if (i == skipIndex) continue
            var v = words[i] and 0xFFFF
            for (b in 0 until 2) {
                val byte = if (b == 0) (v ushr 8) and 0xFF else v and 0xFF
                crc = crc xor (byte shl 8)
                repeat(8) {
                    crc = if ((crc and 0x8000) != 0) {
                        ((crc shl 1) xor POLY) and 0xFFFF
                    } else {
                        (crc shl 1) and 0xFFFF
                    }
                }
            }
        }
        return crc and 0xFFFF
    }

    /** True si el CRC almacenado en words[CRC_INDEX] coincide con el calculado. */
    fun isValid(words: IntArray): Boolean {
        if (words.size <= CRC_INDEX) return false
        val stored = words[CRC_INDEX] and 0xFFFF
        return stored == compute(words)
    }
}
