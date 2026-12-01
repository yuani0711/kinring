package org.yuani.kinring.platform

import org.yuani.kinring.kit.DrillResult
import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitEntry
import org.yuani.kinring.kit.KitException
import org.yuani.kinring.kit.KitVault
import org.yuani.kinring.testing.runSuspend
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class JavaPlatformTest {
    private val cipher = JavaCryptoCipher()

    private fun hex(text: String): ByteArray =
        text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun seal(key: ByteArray, nonce: ByteArray, plaintext: ByteArray, aad: ByteArray): ByteArray =
        runSuspend { cipher.seal(key, nonce, plaintext, aad) }

    private fun open(key: ByteArray, nonce: ByteArray, sealed: ByteArray, aad: ByteArray): ByteArray? =
        runSuspend { cipher.open(key, nonce, sealed, aad) }

    @Test
    fun matchesTheGcmSpecificationTestCases() {
        // McGrew and Viega, "The Galois/Counter Mode of Operation", test
        // cases 13 and 14: AES-256, all-zero key and nonce.
        val zeroKey = ByteArray(32)
        val zeroNonce = ByteArray(12)
        assertContentEquals(
            hex("530f8afbc74536b9a963b4f1c4cb738b"),
            seal(zeroKey, zeroNonce, ByteArray(0), ByteArray(0)),
        )
        assertContentEquals(
            hex("cea7403d4d606b6e074ec5d3baf39d18d0d1c8a799996bf0265b98b5d48ab919"),
            seal(zeroKey, zeroNonce, ByteArray(16), ByteArray(0)),
        )
    }

    @Test
    fun matchesAnIndependentImplementationWithAssociatedData() {
        // Produced by the Python "cryptography" library (OpenSSL).
        val key = ByteArray(32) { it.toByte() }
        val nonce = ByteArray(12) { (100 + it).toByte() }
        val sealed = seal(key, nonce, "家人 kinring".encodeToByteArray(), "header".encodeToByteArray())
        assertContentEquals(
            hex("adb56882c35376f5570c2d81b4022486393ad9cd63d5d826e76643991c58"),
            sealed,
        )
        assertEquals("家人 kinring", open(key, nonce, sealed, "header".encodeToByteArray())?.decodeToString())
    }

    @Test
    fun openRejectsAWrongKeyNonceDataOrAssociatedData() {
        val key = ByteArray(32) { 1 }
        val nonce = ByteArray(12) { 2 }
        val aad = byteArrayOf(3)
        val sealed = seal(key, nonce, byteArrayOf(4, 5, 6), aad)

        assertNull(open(ByteArray(32) { 9 }, nonce, sealed, aad))
        assertNull(open(key, ByteArray(12) { 9 }, sealed, aad))
        assertNull(open(key, nonce, sealed, byteArrayOf(9)))
        assertNull(open(key, nonce, sealed.copyOf().also { it[0] = (it[0] + 1).toByte() }, aad))
        assertNull(open(key, nonce, sealed.copyOf(sealed.size - 1), aad))
        assertNull(open(key, nonce, ByteArray(3), aad))
    }

    @Test
    fun rejectsKeysAndNoncesOfTheWrongSize() {
        assertFailsWith<IllegalArgumentException> { seal(ByteArray(16), ByteArray(12), ByteArray(0), ByteArray(0)) }
        assertFailsWith<IllegalArgumentException> { seal(ByteArray(32), ByteArray(16), ByteArray(0), ByteArray(0)) }
    }

    @Test
    fun secureRandomReturnsTheRequestedSizeAndVaries() {
        val random = JavaSecureRandom()
        assertEquals(0, random.nextBytes(0).size)
        val first = random.nextBytes(32)
        val second = random.nextBytes(32)
        assertEquals(32, first.size)
        assertFalse(first.contentEquals(second))
    }

    @Test
    fun aRealKitRoundTripsEndToEnd() {
        val vault = KitVault(JavaCryptoCipher(), JavaSecureRandom())
        val content = KitContent(
            ownerName = "An-I",
            updatedAtEpochSeconds = 1_795_000_000L,
            entries = listOf(KitEntry(KitCategory.LETTER, "給家人", "謝謝你們。", recipient = "家人")),
        )
        val kit = runSuspend { vault.create(content, threshold = 3, shareCount = 5, withSealedShare = true) }
        val gathered = listOf(kit.shares[0], kit.shares[2], kit.shares[4], kit.shares.last())

        assertEquals(DrillResult.PASSED, runSuspend { vault.drill(kit.kitFile, gathered) })
        assertEquals(content, runSuspend { vault.open(kit.kitFile, gathered) })

        val familyOnly = kit.shares.take(5)
        assertEquals(DrillResult.INCOMPLETE, runSuspend { vault.drill(kit.kitFile, familyOnly) })
        val failure = assertFailsWith<KitException> { runSuspend { vault.open(kit.kitFile, familyOnly) } }
        assertEquals(KitException.Reason.NOT_ENOUGH_SHARES, failure.reason)
    }
}
