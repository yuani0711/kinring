package org.yuani.kinring.voice

import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ImaAdpcmTest {
    // Produced by Python's audioop.lin2adpcm, an independent IMA ADPCM
    // implementation, with each byte's nibbles swapped (audioop stores
    // the first sample in the high four bits).
    private val samples = shortArrayOf(
        -100, 1994, 4018, 5912, 7620, 9096, 10097, 10989, 11550, 11764, 11629, 10952, 10148, 9046,
        7680, 6094, 4336, 2261, 326, -1609, -3487, -5250, -7047, -8428, -9553, -10389, -10911,
        -11105, -11164, -10694, -9909, -8833, -7498, -6145, -4419, -2571, -656, 1269, 2950, 4731,
    )
    private val encoded = "7f77777707889898aaaaabbb9a99104335444332"
    private val decoded = shortArrayOf(
        -11, 19, 82, 218, 511, 1142, 2499, 5409, 11645, 12536, 11726, 10990, 10321, 8496, 7943,
        6434, 4147, 2069, 179, -1538, -3723, -5143, -6950, -8592, -9658, -10240, -10768, -11248,
        -11103, -10706, -9865, -8880, -7423, -6065, -4478, -2558, -751, 1361, 2781, 4588,
    )

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

    @Test
    fun encodingMatchesTheReference() {
        assertEquals(encoded, hex(ImaAdpcm.encode(samples)))
    }

    @Test
    fun decodingMatchesTheReference() {
        assertContentEquals(decoded, ImaAdpcm.decode(ImaAdpcm.encode(samples), samples.size))
    }

    @Test
    fun twoSamplesShareAByte() {
        assertEquals(0, ImaAdpcm.encodedSize(0))
        assertEquals(1, ImaAdpcm.encodedSize(1))
        assertEquals(1, ImaAdpcm.encodedSize(2))
        assertEquals(2, ImaAdpcm.encodedSize(3))
        assertEquals(3, ImaAdpcm.encode(ShortArray(5)).size)
    }

    @Test
    fun speechLikeAudioSurvivesWithGoodQuality() {
        val rate = 16_000
        val tone = ShortArray(rate) { i ->
            (6000 * sin(2 * PI * 220 * i / rate) + 3000 * sin(2 * PI * 660 * i / rate)).toInt().toShort()
        }
        val back = ImaAdpcm.decode(ImaAdpcm.encode(tone), tone.size)
        var signal = 0.0
        var noise = 0.0
        // Skip the first few milliseconds, while the step size adapts.
        for (i in 400 until tone.size) {
            signal += tone[i].toDouble() * tone[i]
            val error = tone[i] - back[i].toDouble()
            noise += error * error
        }
        val snr = 10 * log10(signal / noise)
        assertTrue(snr > 20, "signal-to-noise ratio was $snr dB")
    }
}
