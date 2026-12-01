package org.yuani.kinring.encoding

/**
 * Crockford's Base32: five bits per symbol, using digits and upper-case
 * letters without I, L, O and U.
 */
internal object CrockfordBase32 {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val BITS_PER_SYMBOL = 5
    private const val BITS_PER_BYTE = 8
    private const val SYMBOL_MASK = 31
    private const val NOT_A_SYMBOL = -1

    /** Encodes [bytes]; the final symbol is padded with zero bits. */
    fun encode(bytes: ByteArray): String {
        val text = StringBuilder((bytes.size * BITS_PER_BYTE + BITS_PER_SYMBOL - 1) / BITS_PER_SYMBOL)
        var buffer = 0
        var bits = 0
        for (byte in bytes) {
            buffer = (buffer shl BITS_PER_BYTE) or (byte.toInt() and 0xFF)
            bits += BITS_PER_BYTE
            while (bits >= BITS_PER_SYMBOL) {
                bits -= BITS_PER_SYMBOL
                text.append(ALPHABET[(buffer shr bits) and SYMBOL_MASK])
            }
            buffer = buffer and ((1 shl bits) - 1)
        }
        if (bits > 0) {
            text.append(ALPHABET[(buffer shl (BITS_PER_SYMBOL - bits)) and SYMBOL_MASK])
        }
        return text.toString()
    }

    /**
     * Decodes [symbols], which must contain only Base32 symbols.
     *
     * @return the bytes, or null if a character is not a symbol or the
     *   length and padding could not have come from [encode].
     */
    fun decodeOrNull(symbols: String): ByteArray? {
        val bytes = ByteArray(symbols.length * BITS_PER_SYMBOL / BITS_PER_BYTE)
        var buffer = 0
        var bits = 0
        var position = 0
        for (symbol in symbols) {
            val value = valueOf(symbol)
            if (value == NOT_A_SYMBOL) return null
            buffer = (buffer shl BITS_PER_SYMBOL) or value
            bits += BITS_PER_SYMBOL
            if (bits >= BITS_PER_BYTE) {
                bits -= BITS_PER_BYTE
                bytes[position++] = (buffer shr bits).toByte()
                buffer = buffer and ((1 shl bits) - 1)
            }
        }
        // Leftover bits are padding: fewer than one symbol, and all zero.
        val isCanonical = bits < BITS_PER_SYMBOL && buffer == 0
        return if (isCanonical) bytes else null
    }

    /** True if [char] can be read as a symbol, including the lenient forms. */
    fun isSymbol(char: Char): Boolean = valueOf(char) != NOT_A_SYMBOL

    private fun valueOf(char: Char): Int = when (val upper = char.uppercaseChar()) {
        'O' -> 0
        'I', 'L' -> 1
        else -> ALPHABET.indexOf(upper)
    }
}
