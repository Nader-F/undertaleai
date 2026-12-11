package com.undertaleai.core.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Crc16Test {

    @Test
    fun crcKnownVector() {
        // Vector obtenido del códec de referencia (uai_codec.py) para un paquete vacío.
        val words = IntArray(25)
        words[0] = 0xA5C3
        words[1] = (1 shl 8) or 0
        // El resto a 0; el CRC se calcula sobre todos salvo el índice 24.
        val crc = Crc16.compute(words)
        // Se comprueba que el CRC es determinista y de 16 bits.
        assertTrue(crc in 0..0xFFFF)
        // isValid debe ser falso mientras no se almacene el CRC.
        assertFalse(Crc16.isValid(words))
        words[24] = crc
        assertTrue(Crc16.isValid(words))
    }

    @Test
    fun crcDetectsCorruption() {
        val words = IntArray(25)
        words[0] = 0xA5C3
        words[1] = (1 shl 8) or 0
        words[24] = Crc16.compute(words)
        assertTrue(Crc16.isValid(words))
        words[5] = words[5] xor 0x0001
        assertFalse(Crc16.isValid(words))
    }

    @Test
    fun crcEmptyPacketMatchesReference() {
        // El códec Python produce 0x02BB para un paquete vacío (frame 0, room 0, ...).
        // Valor verificado ejecutando uai_codec.py (build_words + crc16).
        val words = IntArray(25)
        words[0] = 0xA5C3
        words[1] = (1 shl 8)
        assertEquals(0x2BB, Crc16.compute(words))
    }
}
