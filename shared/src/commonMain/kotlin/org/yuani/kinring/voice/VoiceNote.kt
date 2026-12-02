package org.yuani.kinring.voice

import kotlin.math.abs

/**
 * A recorded message, kept compressed with [ImaAdpcm].
 *
 * @property sampleRate samples a second.
 * @property sampleCount how many samples were recorded.
 * @property encoded the compressed audio.
 */
class VoiceNote(val sampleRate: Int, val sampleCount: Int, val encoded: ByteArray) {
    init {
        require(sampleRate in MIN_SAMPLE_RATE..MAX_SAMPLE_RATE) { "Unusual sample rate $sampleRate" }
        require(sampleCount >= 0) { "Negative sample count" }
        require(encoded.size == ImaAdpcm.encodedSize(sampleCount)) { "Encoded size does not match the sample count" }
    }

    val durationSeconds: Double get() = sampleCount.toDouble() / sampleRate

    /** The audio as 16-bit samples, for playing. */
    fun samples(): ShortArray = ImaAdpcm.decode(encoded, sampleCount)

    /**
     * How loud each of [bars] equal slices of the message is, from 0 to 1,
     * for drawing a waveform. The loudest slice is 1.
     */
    fun peaks(bars: Int): FloatArray {
        val samples = samples()
        if (bars <= 0 || samples.isEmpty()) return FloatArray(maxOf(bars, 0))
        val levels = FloatArray(bars) { bar ->
            val from = (bar.toLong() * samples.size / bars).toInt()
            val to = maxOf(from + 1, ((bar + 1).toLong() * samples.size / bars).toInt()).coerceAtMost(samples.size)
            var sum = 0L
            for (index in from until to) sum += abs(samples[index].toInt())
            sum.toFloat() / (to - from)
        }
        val loudest = levels.maxOrNull()?.takeIf { it > 0f } ?: return levels
        return FloatArray(bars) { levels[it] / loudest }
    }

    override fun equals(other: Any?): Boolean = other is VoiceNote &&
        sampleRate == other.sampleRate && sampleCount == other.sampleCount && encoded.contentEquals(other.encoded)

    override fun hashCode(): Int = (sampleRate * 31 + sampleCount) * 31 + encoded.contentHashCode()

    override fun toString(): String = "VoiceNote(${sampleCount} samples at $sampleRate Hz)"

    companion object {
        /** The rate the apps record at: clear for speech, small when compressed. */
        const val SAMPLE_RATE = 16_000

        /**
         * The longest message the apps record, in seconds: ten minutes,
         * the same as Taiwan's organ donation voice card.
         */
        const val MAX_SECONDS = 600

        const val MIN_SAMPLE_RATE = 4_000
        const val MAX_SAMPLE_RATE = 48_000

        /** Compresses freshly recorded [samples]. */
        fun of(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): VoiceNote =
            VoiceNote(sampleRate, samples.size, ImaAdpcm.encode(samples))
    }
}
