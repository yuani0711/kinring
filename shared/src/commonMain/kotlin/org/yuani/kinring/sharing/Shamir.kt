package org.yuani.kinring.sharing

/**
 * Shamir's Secret Sharing over GF(2^8).
 *
 * A secret is split into `shareCount` shares so that any `threshold` of them
 * rebuild it, while any smaller set is statistically independent of the
 * secret: it reveals nothing, however much computing power is applied.
 *
 * Each secret byte is shared independently. For one byte `s`, pick a random
 * polynomial of degree `threshold - 1` whose constant term is `s`:
 *
 *     f(x) = s + c1*x + c2*x^2 + ... + c(k-1)*x^(k-1)
 *
 * Share `i` holds `f(i)`. Any `k` points determine the polynomial, and
 * evaluating it at 0 gives back `s`.
 */
object Shamir {
    /** Smallest useful threshold; a threshold of 1 would hand everyone the secret. */
    const val MIN_THRESHOLD = 2

    /** GF(2^8) has 255 non-zero x-coordinates, so at most 255 shares. */
    const val MAX_SHARES = Share.MAX_INDEX

    /**
     * Splits [secret] into [shareCount] shares, any [threshold] of which
     * recover it.
     *
     * @param random supplies the polynomial coefficients; must be a CSPRNG
     *   outside tests.
     * @return shares with indices 1..[shareCount], in order.
     */
    fun split(
        secret: ByteArray,
        threshold: Int,
        shareCount: Int,
        random: SecureRandomSource,
    ): List<Share> {
        require(secret.isNotEmpty()) { "Secret must not be empty." }
        require(threshold >= MIN_THRESHOLD) {
            "Threshold must be at least $MIN_THRESHOLD, was $threshold."
        }
        require(shareCount in threshold..MAX_SHARES) {
            "Share count must be in $threshold..$MAX_SHARES, was $shareCount."
        }

        val randomPerByte = threshold - 1
        val coefficients = random.nextBytes(secret.size * randomPerByte)
        check(coefficients.size == secret.size * randomPerByte) {
            "Random source returned ${coefficients.size} bytes, expected ${secret.size * randomPerByte}."
        }

        val outputs = Array(shareCount) { ByteArray(secret.size) }
        for (position in secret.indices) {
            val constant = secret[position].toInt() and 0xFF
            val offset = position * randomPerByte
            for (shareNumber in 0 until shareCount) {
                val x = shareNumber + 1
                // Horner's rule, from the highest-degree coefficient down.
                var y = 0
                for (degree in randomPerByte - 1 downTo 0) {
                    val coefficient = coefficients[offset + degree].toInt() and 0xFF
                    y = Gf256.add(Gf256.mul(y, x), coefficient)
                }
                y = Gf256.add(Gf256.mul(y, x), constant)
                outputs[shareNumber][position] = y.toByte()
            }
        }
        coefficients.fill(0)

        return outputs.mapIndexed { shareNumber, bytes -> Share(shareNumber + 1, bytes) }
    }

    /**
     * Rebuilds a secret from [shares] by Lagrange interpolation at x = 0.
     *
     * This function cannot tell whether enough shares were supplied: with
     * fewer than the original threshold, or with a share from a different
     * split, it returns bytes that are simply wrong. Callers must verify the
     * result independently, for example by using it as a key for
     * authenticated decryption.
     *
     * @throws IllegalArgumentException if the shares are empty, repeat an
     *   index, or differ in length.
     */
    fun combine(shares: List<Share>): ByteArray {
        require(shares.isNotEmpty()) { "At least one share is required." }
        val size = shares.first().size
        require(shares.all { it.size == size }) { "All shares must have the same length." }
        require(shares.map { it.index }.toSet().size == shares.size) {
            "Each share may be used only once; found a repeated index."
        }

        val weights = IntArray(shares.size) { i -> lagrangeWeightAtZero(shares, i) }
        val secret = ByteArray(size)
        for (position in 0 until size) {
            var value = 0
            for (i in shares.indices) {
                value = Gf256.add(value, Gf256.mul(shares[i].byteAt(position), weights[i]))
            }
            secret[position] = value.toByte()
        }
        return secret
    }

    /**
     * The Lagrange basis polynomial for share [i], evaluated at 0:
     * the product over every other share j of x_j / (x_j - x_i).
     * Subtraction is XOR in this field.
     */
    private fun lagrangeWeightAtZero(shares: List<Share>, i: Int): Int {
        val xi = shares[i].index
        var numerator = 1
        var denominator = 1
        for (j in shares.indices) {
            if (j == i) continue
            val xj = shares[j].index
            numerator = Gf256.mul(numerator, xj)
            denominator = Gf256.mul(denominator, Gf256.add(xj, xi))
        }
        return Gf256.div(numerator, denominator)
    }
}
