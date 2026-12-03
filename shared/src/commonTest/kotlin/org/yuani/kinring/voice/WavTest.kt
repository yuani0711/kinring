package org.yuani.kinring.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class WavTest {
    @Test
    fun theHeaderDescribes16BitMonoPcm() {
        val wav = Wav.encode(shortArrayOf(1, -2, 0x1234), 16_000)
        fun ascii(at: Int) = wav.copyOfRange(at, at + 4).decodeToString()
        fun int32(at: Int) = (0 until 4).sumOf { (wav[at + it].toInt() and 0xFF) shl (8 * it) }
        fun int16(at: Int) = (wav[at].toInt() and 0xFF) or ((wav[at + 1].toInt() and 0xFF) shl 8)

        assertEquals(44 + 6, wav.size)
        assertEquals("RIFF", ascii(0))
        assertEquals(wav.size - 8, int32(4))
        assertEquals("WAVE", ascii(8))
        assertEquals("fmt ", ascii(12))
        assertEquals(16, int32(16))
        assertEquals(1, int16(20))
        assertEquals(1, int16(22))
        assertEquals(16_000, int32(24))
        assertEquals(32_000, int32(28))
        assertEquals(2, int16(32))
        assertEquals(16, int16(34))
        assertEquals("data", ascii(36))
        assertEquals(6, int32(40))
        assertEquals(listOf(1, 0xFFFE, 0x1234), listOf(int16(44), int16(46), int16(48)))
    }
}
