package org.yuani.kinring.sharing

import org.yuani.kinring.testing.CountingRandom
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class ShamirTest {
    /** Replays a fixed byte sequence so that splits are reproducible. */
    private class FixedRandom(private val bytes: ByteArray) : SecureRandomSource {
        override fun nextBytes(size: Int): ByteArray = bytes.copyOf(size)
    }


    private fun hex(text: String): ByteArray =
        text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private val secret = "kinring".encodeToByteArray()

    // Known-answer vector: 3-of-5 split of "kinring" with fixed
    // coefficients, produced by an independent reference implementation
    // (log/antilog tables, generator 0x03) rather than by this code.
    private val vectorCoefficients = hex("0b30557a9fc4e90e33587da2c7ec")
    private val vectorShares = listOf(
        Share(1, hex("5046359502b14c")),
        Share(2, hex("bd307683742a6f")),
        Share(3, hex("861f2d641ff544")),
        Share(4, hex("6ac7d01b524f14")),
        Share(5, hex("51e88bfc39903f")),
    )

    @Test
    fun splitMatchesKnownAnswerVector() {
        val shares = Shamir.split(secret, threshold = 3, shareCount = 5, FixedRandom(vectorCoefficients))
        assertEquals(vectorShares, shares)
    }

    @Test
    fun combineMatchesKnownAnswerVector() {
        assertContentEquals(secret, Shamir.combine(vectorShares.take(3)))
        assertContentEquals(secret, Shamir.combine(vectorShares.takeLast(3)))
    }

    @Test
    fun everyThresholdSubsetRecoversTheSecret() {
        val shares = Shamir.split(secret, threshold = 3, shareCount = 5, CountingRandom())
        for (a in 0 until 5) for (b in a + 1 until 5) for (c in b + 1 until 5) {
            val subset = listOf(shares[a], shares[b], shares[c])
            assertContentEquals(secret, Shamir.combine(subset), "shares $a, $b, $c")
        }
    }

    @Test
    fun shareOrderDoesNotMatter() {
        val shares = Shamir.split(secret, threshold = 3, shareCount = 5, CountingRandom())
        assertContentEquals(secret, Shamir.combine(listOf(shares[4], shares[0], shares[2])))
    }

    @Test
    fun moreSharesThanTheThresholdStillRecover() {
        val shares = Shamir.split(secret, threshold = 3, shareCount = 5, CountingRandom())
        assertContentEquals(secret, Shamir.combine(shares))
    }

    @Test
    fun fewerSharesThanTheThresholdDoNotRecover() {
        val recovered = Shamir.combine(vectorShares.take(2))
        assertFalse(secret.contentEquals(recovered))
    }

    @Test
    fun roundTripsAcrossParametersAndSecretLengths() {
        val random = CountingRandom(seedFor("round-trip"))
        for (length in listOf(1, 16, 32, 257)) {
            val input = random.nextBytes(length)
            for ((threshold, count) in listOf(2 to 2, 2 to 3, 3 to 5, 5 to 8, 255 to 255)) {
                val shares = Shamir.split(input, threshold, count, random)
                assertEquals(count, shares.size)
                assertContentEquals(
                    input,
                    Shamir.combine(shares.takeLast(threshold)),
                    "length $length, $threshold of $count",
                )
            }
        }
    }

    @Test
    fun freshRandomnessGivesDifferentSharesForTheSameSecret() {
        val first = Shamir.split(secret, 3, 5, CountingRandom(1))
        val second = Shamir.split(secret, 3, 5, CountingRandom(2))
        assertNotEquals(first, second)
    }

    @Test
    fun splitRejectsInvalidParameters() {
        val random = CountingRandom()
        assertFailsWith<IllegalArgumentException> { Shamir.split(ByteArray(0), 2, 3, random) }
        assertFailsWith<IllegalArgumentException> { Shamir.split(secret, 1, 3, random) }
        assertFailsWith<IllegalArgumentException> { Shamir.split(secret, 4, 3, random) }
        assertFailsWith<IllegalArgumentException> { Shamir.split(secret, 2, 256, random) }
    }

    @Test
    fun splitFailsWhenTheRandomSourceReturnsTooFewBytes() {
        val short = SecureRandomSource { ByteArray(1) }
        assertFailsWith<IllegalStateException> { Shamir.split(secret, 3, 5, short) }
    }

    @Test
    fun combineRejectsMalformedInput() {
        assertFailsWith<IllegalArgumentException> { Shamir.combine(emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            Shamir.combine(listOf(vectorShares[0], vectorShares[0]))
        }
        assertFailsWith<IllegalArgumentException> {
            Shamir.combine(listOf(vectorShares[0], Share(2, ByteArray(3))))
        }
    }

    @Test
    fun shareRejectsOutOfRangeIndexAndEmptyData() {
        assertFailsWith<IllegalArgumentException> { Share(0, ByteArray(1)) }
        assertFailsWith<IllegalArgumentException> { Share(256, ByteArray(1)) }
        assertFailsWith<IllegalArgumentException> { Share(1, ByteArray(0)) }
    }

    @Test
    fun shareIsImmutableAndDoesNotPrintItsData() {
        val source = byteArrayOf(1, 2, 3)
        val share = Share(7, source)
        source[0] = 99
        share.data[1] = 99
        assertContentEquals(byteArrayOf(1, 2, 3), share.data)
        assertEquals("Share(index=7, size=3)", share.toString())
    }

    private fun seedFor(name: String): Int = name.fold(17) { acc, char -> acc * 31 + char.code }
}
