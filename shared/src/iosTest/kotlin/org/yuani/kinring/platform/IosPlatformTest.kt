package org.yuani.kinring.platform

import org.yuani.kinring.crypto.GcmCipher
import org.yuani.kinring.testing.runSuspend
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * The iOS cipher, run on the simulator: CommonCrypto's AES under the
 * shared GCM mode must give exactly the GCM specification's results, the
 * same ones the JVM tests check against the JDK.
 */
class IosPlatformTest {
    private val cipher = GcmCipher(CommonCryptoAes())

    private fun hex(text: String): ByteArray = text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test
    fun matchesTheGcmSpecificationTestCases() = runSuspend {
        assertContentEquals(hex("530f8afbc74536b9a963b4f1c4cb738b"), cipher.seal(ByteArray(32), ByteArray(12), ByteArray(0), ByteArray(0)))
        val key = hex("feffe9928665731c6d6a8f9467308308feffe9928665731c6d6a8f9467308308")
        val nonce = hex("cafebabefacedbaddecaf888")
        val plaintext = hex(
            "d9313225f88406e5a55909c5aff5269a86a7a9531534f7da2e4c303d8a318a72" +
                "1c3c0c95956809532fcf0e2449a6b525b16aedf5aa0de657ba637b39",
        )
        val aad = hex("feedfacedeadbeeffeedfacedeadbeefabaddad2")
        val expected = hex(
            "522dc1f099567d07f47f37a32a84427d643a8cdcbfe5c0c97598a2bd2555d1aa" +
                "8cb08e48590dbb3da7b08b1056828838c5f61e6393ba7a0abcc9f662" +
                "76fc6ece0f4e1768cddf8853bb2d551b",
        )
        assertContentEquals(expected, cipher.seal(key, nonce, plaintext, aad))
        assertContentEquals(plaintext, cipher.open(key, nonce, expected, aad))
        assertNull(cipher.open(key, nonce, expected.copyOf().also { it[0] = 0 }, aad))
    }

    @Test
    fun secureRandomReturnsTheRequestedSizeAndVaries() {
        val random = AppleSecureRandom()
        assertEquals(32, random.nextBytes(32).size)
        assertEquals(0, random.nextBytes(0).size)
        assertFalse(random.nextBytes(32).contentEquals(random.nextBytes(32)))
    }
}
