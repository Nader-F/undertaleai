package com.undertaleai.core.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UaiDecoderTest {

    private val encoder = UaiEncoder()
    private val decoder = UaiDecoder()

    private fun sampleHazards(n: Int): List<UaiHazard> = (0 until n).map { k ->
        UaiHazard(
            cls = 100 + k,
            type = k % 4,
            x = 50f + k * 10f,
            y = 100f - k * 5f,
            vx = 1.5f - k * 0.1f,
            vy = -2f + k * 0.2f,
            e1 = k,
            e2 = k * 2
        )
    }

    private fun roundTrip(hazards: List<UaiHazard>, ox: Int = 0, oy: Int = 0) {
        val w = if (ox > 0) 1024 else 640
        val words = encoder.buildWords(
            frame = 12345, room = 7, mnFight = 10, myFight = 20, bmEnUno = 3,
            hp = 92, maxHp = 92, km = 40, invc = 30,
            x = 123.25f, y = 200.5f, hspeed = 4f, vspeed = 0f,
            movement = 2, jumpStage = 1, keys = 0b1010, sp = 1f,
            border = floatArrayOf(100f, 200f, 300f, 400f),
            turnTimer = 150,
            hazards = hazards
        )
        val pixels = encoder.render(words, w, 480, ox, oy)
        val packet = decoder.decodePixels(pixels, w, 480, ox, oy)
        assertNotNull("El paquete debe decodificarse", packet)
        packet!!
        assertEquals(12345, packet.header.frame)
        assertEquals(7, packet.header.room)
        assertEquals(92, packet.header.hp)
        assertEquals(123.25f, packet.header.x, 0.01f)
        assertEquals(200.5f, packet.header.y, 0.01f)
        assertEquals(4f, packet.header.hspeed, 0.01f)
        assertEquals(2, packet.header.movement)
        assertEquals(0b1010, packet.header.keys)
        assertEquals(1f, packet.header.sp, 0.01f)
        assertEquals(150, packet.header.turnTimer)
        assertEquals(hazards.size, packet.hazardCount)
        for (i in hazards.indices) {
            val h = packet.hazards[i]
            assertEquals(hazards[i].cls, h.cls)
            assertEquals(hazards[i].type, h.type)
            assertEquals(hazards[i].x, h.x, 0.01f)
            assertEquals(hazards[i].y, h.y, 0.01f)
            assertEquals(hazards[i].vx, h.vx, 0.01f)
            assertEquals(hazards[i].vy, h.vy, 0.01f)
            assertEquals(hazards[i].e1, h.e1)
            assertEquals(hazards[i].e2, h.e2)
        }
    }

    @Test
    fun roundTripNoHazards() = roundTrip(emptyList())

    @Test
    fun roundTripOneHazard() = roundTrip(sampleHazards(1))

    @Test
    fun roundTripMaxHazards() = roundTrip(sampleHazards(32))

    @Test
    fun roundTripWithOffset() = roundTrip(sampleHazards(5), ox = 33, oy = 21)

    @Test
    fun rejectsBadMagic() {
        val words = encoder.buildWords(
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0f, 0f, 0f, 0f, 0, 0, 0, 0f,
            floatArrayOf(0f, 0f, 0f, 0f), 0, emptyList()
        )
        words[0] = 0x0000
        assertNull(decoder.parse(words))
    }

    @Test
    fun rejectsBadCrc() {
        val words = encoder.buildWords(
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0f, 0f, 0f, 0f, 0, 0, 0, 0f,
            floatArrayOf(0f, 0f, 0f, 0f), 0, emptyList()
        )
        words[Crc16.CRC_INDEX] = words[Crc16.CRC_INDEX] xor 0xFFFF
        assertNull(decoder.parse(words))
    }

    @Test
    fun rejectsTooManyHazards() {
        // hazardCount > 32 debe rechazarse aunque el CRC sea válido.
        val words = IntArray(UaiDecoder.HDR)
        words[0] = UaiDecoder.MAGIC
        words[1] = (UaiDecoder.VERSION shl 8) or 33
        words[Crc16.CRC_INDEX] = Crc16.compute(words)
        assertNull(decoder.parse(words))
    }

    @Test
    fun decodedHazardCountMatchesHeader() {
        val packet = decoder.decodePixels(
            encoder.render(
                encoder.buildWords(
                    1, 1, 1, 1, 1, 1, 1, 1, 1, 0f, 0f, 0f, 0f, 0, 0, 0, 0f,
                    floatArrayOf(0f, 0f, 0f, 0f), 0, sampleHazards(3)
                )
            ), 640, 480
        )
        assertNotNull(packet)
        assertTrue(packet!!.hazardCount == 3)
    }
}
