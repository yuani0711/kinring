package org.yuani.kinring.qr

/**
 * Reed-Solomon error correction as used by QR codes.
 *
 * The arithmetic is in GF(2^8) with the polynomial x^8 + x^4 + x^3 + x^2 + 1
 * (0x11D). That is a different field from the one secret sharing uses,
 * which is why this does not reuse `Gf256`.
 */
internal object ReedSolomon {
    private const val REDUCTION = 0x11D

    /**
     * Coefficients of the generator polynomial of the given [degree],
     * highest power first, without the leading 1.
     */
    fun generator(degree: Int): ByteArray {
        val result = ByteArray(degree)
        result[degree - 1] = 1
        var root = 1
        repeat(degree) {
            for (j in 0 until degree) {
                result[j] = multiply(result[j].toInt() and 0xFF, root).toByte()
                if (j + 1 < degree) result[j] = (result[j].toInt() xor result[j + 1].toInt()).toByte()
            }
            root = multiply(root, 2)
        }
        return result
    }

    /** The error correction codewords for [data]: its remainder modulo [generator]. */
    fun remainder(data: ByteArray, generator: ByteArray): ByteArray {
        val result = ByteArray(generator.size)
        for (byte in data) {
            val factor = (byte.toInt() xor result[0].toInt()) and 0xFF
            result.copyInto(result, 0, 1, result.size)
            result[result.size - 1] = 0
            for (i in result.indices) {
                result[i] = (result[i].toInt() xor multiply(generator[i].toInt() and 0xFF, factor)).toByte()
            }
        }
        return result
    }

    private fun multiply(a: Int, b: Int): Int {
        var product = 0
        for (bit in 7 downTo 0) {
            product = (product shl 1) xor ((product ushr 7) * REDUCTION)
            product = product xor (((b ushr bit) and 1) * a)
        }
        return product
    }
}
