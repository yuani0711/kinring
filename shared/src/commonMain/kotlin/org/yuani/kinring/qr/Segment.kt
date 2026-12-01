package org.yuani.kinring.qr

/**
 * The text of a QR code, prepared for one encoding mode.
 *
 * @property modeIndicator the four-bit mode marker.
 * @property characterCount what the count field holds: characters in
 *   alphanumeric mode, bytes in byte mode.
 */
internal class Segment private constructor(
    private val modeIndicator: Int,
    private val characterCount: Int,
    private val payload: BitBuffer,
    private val isAlphanumeric: Boolean,
) {
    /** Bits needed in [version], including the mode and count fields. */
    fun bitLength(version: Int): Int = MODE_BITS + countBits(version) + payload.length

    /**
     * Builds the data codewords: the segment, a terminator, padding to a
     * whole byte, then alternating pad bytes up to [capacity].
     */
    fun toCodewords(version: Int, capacity: Int): ByteArray {
        val bits = BitBuffer()
        bits.append(modeIndicator, MODE_BITS)
        bits.append(characterCount, countBits(version))
        bits.append(payload)

        val capacityBits = capacity * BITS_PER_BYTE
        check(bits.length <= capacityBits) { "Segment does not fit the chosen version." }
        bits.append(0, minOf(TERMINATOR_BITS, capacityBits - bits.length))
        bits.append(0, (BITS_PER_BYTE - bits.length % BITS_PER_BYTE) % BITS_PER_BYTE)
        var pad = PAD_FIRST
        while (bits.length < capacityBits) {
            bits.append(pad, BITS_PER_BYTE)
            pad = pad xor (PAD_FIRST xor PAD_SECOND)
        }
        return bits.toBytes()
    }

    private fun countBits(version: Int): Int = when {
        version < WIDE_COUNT_FROM -> if (isAlphanumeric) 9 else 8
        else -> if (isAlphanumeric) 11 else 16
    }

    companion object {
        private const val ALPHANUMERIC = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ $%*+-./:"
        private const val MODE_ALPHANUMERIC = 0x2
        private const val MODE_BYTE = 0x4
        private const val MODE_BITS = 4
        private const val TERMINATOR_BITS = 4
        private const val BITS_PER_BYTE = 8
        private const val PAD_FIRST = 0xEC
        private const val PAD_SECOND = 0x11
        private const val WIDE_COUNT_FROM = 10
        private const val PAIR_BITS = 11
        private const val SINGLE_BITS = 6

        /** Picks alphanumeric mode when every character allows it. */
        fun of(text: String): Segment =
            if (text.all { it in ALPHANUMERIC }) alphanumeric(text) else bytes(text)

        private fun alphanumeric(text: String): Segment {
            val bits = BitBuffer()
            var index = 0
            while (index + 1 < text.length) {
                val pair = ALPHANUMERIC.indexOf(text[index]) * ALPHANUMERIC.length +
                    ALPHANUMERIC.indexOf(text[index + 1])
                bits.append(pair, PAIR_BITS)
                index += 2
            }
            if (index < text.length) bits.append(ALPHANUMERIC.indexOf(text[index]), SINGLE_BITS)
            return Segment(MODE_ALPHANUMERIC, text.length, bits, isAlphanumeric = true)
        }

        private fun bytes(text: String): Segment {
            val utf8 = text.encodeToByteArray()
            val bits = BitBuffer()
            for (byte in utf8) bits.append(byte.toInt() and 0xFF, BITS_PER_BYTE)
            return Segment(MODE_BYTE, utf8.size, bits, isAlphanumeric = false)
        }
    }
}

/** A growable sequence of bits, most significant bit first. */
internal class BitBuffer {
    private var bits = BooleanArray(256)

    var length: Int = 0
        private set

    /** Appends the low [count] bits of [value]. */
    fun append(value: Int, count: Int) {
        ensureRoom(count)
        for (shift in count - 1 downTo 0) bits[length++] = (value ushr shift) and 1 == 1
    }

    fun append(other: BitBuffer) {
        ensureRoom(other.length)
        other.bits.copyInto(bits, length, 0, other.length)
        length += other.length
    }

    /** Packs the bits into bytes; [length] must be a multiple of eight. */
    fun toBytes(): ByteArray {
        check(length % 8 == 0) { "Bit length $length is not a whole number of bytes." }
        return ByteArray(length / 8) { index ->
            var byte = 0
            for (bit in 0 until 8) byte = (byte shl 1) or (if (bits[index * 8 + bit]) 1 else 0)
            byte.toByte()
        }
    }

    private fun ensureRoom(extra: Int) {
        if (length + extra > bits.size) bits = bits.copyOf(maxOf(bits.size * 2, length + extra))
    }
}
