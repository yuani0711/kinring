package org.yuani.kinring.sharing

/**
 * Arithmetic in the finite field GF(2^8).
 */
internal object Gf256 {
    private const val FIELD_MASK = 0xFF
    private const val REDUCTION = 0x1B
    private const val BITS = 8

    /** Addition and subtraction are the same operation in GF(2^8): XOR. */
    fun add(a: Int, b: Int): Int = a xor b

    /** Multiplies [a] by [b], reducing modulo the field polynomial. */
    fun mul(a: Int, b: Int): Int {
        var multiplicand = a
        var multiplier = b
        var product = 0
        repeat(BITS) {
            // Mask is all ones when the low bit of the multiplier is set.
            product = product xor (multiplicand and -(multiplier and 1))
            multiplier = multiplier shr 1
            val overflow = -((multiplicand shr (BITS - 1)) and 1)
            multiplicand = ((multiplicand shl 1) and FIELD_MASK) xor (REDUCTION and overflow)
        }
        return product
    }

    /**
     * Returns the multiplicative inverse of [a].
     *
     * The non-zero elements form a group of order 255, so a^254 = a^-1.
     * 254 = 0b11111110, computed with a fixed square-and-multiply chain.
     */
    fun inv(a: Int): Int {
        require(a != 0) { "Zero has no multiplicative inverse in GF(2^8)." }
        var power = mul(a, a) // a^2
        var result = power
        repeat(BITS - 2) {
            power = mul(power, power) // a^4, a^8, ... a^128
            result = mul(result, power)
        }
        return result
    }

    /** Divides [a] by [b]. */
    fun div(a: Int, b: Int): Int = mul(a, inv(b))
}
