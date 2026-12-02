package org.yuani.kinring.voice

/**
 * IMA ADPCM: 16-bit audio squeezed to 4 bits a sample.
 *
 * Speech at 16 kHz goes from 32 KB a second to 8 KB, small enough to live
 * inside a kit, and the algorithm is a few dozen lines that every
 * platform runs identically, so a message recorded on one device plays
 * the same on all the others without any codec library.
 *
 * Samples are coded as one continuous stream from a silent start; two
 * samples share a byte, the first in the low four bits.
 */
object ImaAdpcm {
    private val STEPS = intArrayOf(
        7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45,
        50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230,
        253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963,
        1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327,
        3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442,
        11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794,
        32767,
    )
    private val INDEX_CHANGE = intArrayOf(-1, -1, -1, -1, 2, 4, 6, 8)

    /** Bytes needed for [sampleCount] samples. */
    fun encodedSize(sampleCount: Int): Int = (sampleCount + 1) / 2

    fun encode(samples: ShortArray): ByteArray {
        val out = ByteArray(encodedSize(samples.size))
        val state = State()
        for ((position, sample) in samples.withIndex()) {
            val nibble = state.encode(sample.toInt())
            val at = position / 2
            out[at] = if (position % 2 == 0) nibble.toByte() else (out[at].toInt() or (nibble shl 4)).toByte()
        }
        return out
    }

    fun decode(encoded: ByteArray, sampleCount: Int): ShortArray {
        require(encoded.size >= encodedSize(sampleCount)) { "Not enough data for $sampleCount samples" }
        val state = State()
        return ShortArray(sampleCount) { position ->
            val byte = encoded[position / 2].toInt()
            val nibble = if (position % 2 == 0) byte and 0x0F else (byte shr 4) and 0x0F
            state.decode(nibble).toShort()
        }
    }

    /** The predictor and step index shared by the encoder and decoder. */
    private class State {
        private var predicted = 0
        private var index = 0

        fun encode(sample: Int): Int {
            val step = STEPS[index]
            var difference = sample - predicted
            var nibble = 0
            if (difference < 0) {
                nibble = 8
                difference = -difference
            }
            if (difference >= step) {
                nibble = nibble or 4
                difference -= step
            }
            if (difference >= step shr 1) {
                nibble = nibble or 2
                difference -= step shr 1
            }
            if (difference >= step shr 2) nibble = nibble or 1
            // Advance exactly as the decoder will, so the two never drift.
            decode(nibble)
            return nibble
        }

        fun decode(nibble: Int): Int {
            val step = STEPS[index]
            var change = step shr 3
            if (nibble and 4 != 0) change += step
            if (nibble and 2 != 0) change += step shr 1
            if (nibble and 1 != 0) change += step shr 2
            predicted = (if (nibble and 8 != 0) predicted - change else predicted + change)
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            index = (index + INDEX_CHANGE[nibble and 7]).coerceIn(0, STEPS.size - 1)
            return predicted
        }
    }
}
