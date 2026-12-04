package org.yuani.kinring.voice

/**
 * Writes 16-bit mono PCM as a WAV file.
 *
 * Inside a kit, a voice is kept as IMA ADPCM, which is small but which
 * browsers and most players do not play. A keepsake saved from an opened
 * kit has to outlast Kinring itself, so it carries the plainest audio
 * format there is.
 */
object Wav {
    private const val HEADER_SIZE = 44

    fun encode(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val out = ByteArray(HEADER_SIZE + dataSize)
        var at = 0
        fun ascii(text: String) {
            for (c in text) out[at++] = c.code.toByte()
        }

        fun int32(value: Int) {
            for (shift in 0 until 32 step 8) out[at++] = (value ushr shift).toByte()
        }

        fun int16(value: Int) {
            out[at++] = value.toByte()
            out[at++] = (value ushr 8).toByte()
        }

        ascii("RIFF")
        int32(HEADER_SIZE - 8 + dataSize)
        ascii("WAVE")
        ascii("fmt ")
        int32(16) // size of the format chunk
        int16(1) // PCM
        int16(1) // mono
        int32(sampleRate)
        int32(sampleRate * 2) // bytes a second
        int16(2) // bytes a sample
        int16(16) // bits a sample
        ascii("data")
        int32(dataSize)
        for (sample in samples) int16(sample.toInt())
        return out
    }
}
