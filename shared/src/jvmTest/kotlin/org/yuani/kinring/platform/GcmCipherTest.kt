package org.yuani.kinring.platform

import org.yuani.kinring.crypto.AesBlockCipher
import org.yuani.kinring.crypto.AesBlockEncryptor
import org.yuani.kinring.crypto.GcmCipher
import org.yuani.kinring.testing.runSuspend
import java.util.*
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNull

/**
 * Checks the shared GCM mode, which iOS runs over CommonCrypto's AES,
 * using the JDK's AES block cipher underneath: against the GCM
 * specification's test cases, and against the JDK's own AES-GCM.
 */
class GcmCipherTest {
    /** The JDK's raw AES, one block at a time, standing in for CommonCrypto. */
    private val jdkAes = AesBlockCipher { key ->
        val cipher = Cipher.getInstance("AES/ECB/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
        }
        object : AesBlockEncryptor {
            override fun encrypt(block: ByteArray): ByteArray = cipher.doFinal(block)
            override fun close() = Unit
        }
    }
    private val gcm = GcmCipher(jdkAes)
    private val reference = JavaCryptoCipher()

    private fun hex(text: String): ByteArray = text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    @Test
    fun matchesTheSpecificationTestCases() = runSuspend {
        // McGrew and Viega, "The Galois/Counter Mode of Operation":
        // test cases 13 and 14 (zero key and nonce) and 16 (with data).
        assertContentEquals(
            hex("530f8afbc74536b9a963b4f1c4cb738b"),
            gcm.seal(ByteArray(32), ByteArray(12), ByteArray(0), ByteArray(0))
        )
        assertContentEquals(
            hex("cea7403d4d606b6e074ec5d3baf39d18d0d1c8a799996bf0265b98b5d48ab919"),
            gcm.seal(ByteArray(32), ByteArray(12), ByteArray(16), ByteArray(0)),
        )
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
        assertContentEquals(expected, reference.seal(key, nonce, plaintext, aad))
        assertContentEquals(expected, gcm.seal(key, nonce, plaintext, aad))
        assertContentEquals(plaintext, gcm.open(key, nonce, expected, aad))
    }

    @Test
    fun agreesWithTheJdkForManySizes() = runSuspend {
        val random = Random(7)
        for (size in (0..70) + listOf(255, 256, 1000, 4097)) {
            val key = ByteArray(32).also(random::nextBytes)
            val nonce = ByteArray(12).also(random::nextBytes)
            val plaintext = ByteArray(size).also(random::nextBytes)
            val aad = ByteArray(size % 37).also(random::nextBytes)
            val sealed = gcm.seal(key, nonce, plaintext, aad)
            assertContentEquals(reference.seal(key, nonce, plaintext, aad), sealed, "size $size")
            assertContentEquals(plaintext, gcm.open(key, nonce, sealed, aad))
            assertContentEquals(plaintext, reference.open(key, nonce, sealed, aad))
        }
    }

    @Test
    fun anythingAlteredIsRejected() = runSuspend {
        val key = ByteArray(32) { it.toByte() }
        val nonce = ByteArray(12) { (it * 3).toByte() }
        val sealed = gcm.seal(key, nonce, "the letter".encodeToByteArray(), "header".encodeToByteArray())
        for (position in sealed.indices) {
            val changed = sealed.copyOf().also { it[position] = (it[position].toInt() xor 1).toByte() }
            assertNull(gcm.open(key, nonce, changed, "header".encodeToByteArray()))
        }
        assertNull(gcm.open(key, nonce, sealed, "Header".encodeToByteArray()))
        assertNull(gcm.open(key.copyOf().also { it[0] = 9 }, nonce, sealed, "header".encodeToByteArray()))
        assertNull(gcm.open(key, nonce, ByteArray(15), ByteArray(0)))
    }

    @Test
    fun theCounterWrapsLikeTheJdk() = runSuspend {
        // A nonce whose counter starts near the 32-bit boundary is not
        // possible with a 96-bit nonce, but a long message still crosses
        // many low-byte carries; check one that crosses a 256-block carry.
        val key = ByteArray(32) { 1 }
        val nonce = ByteArray(12) { 2 }
        val plaintext = ByteArray(16 * 300) { it.toByte() }
        assertContentEquals(
            reference.seal(key, nonce, plaintext, ByteArray(0)),
            gcm.seal(key, nonce, plaintext, ByteArray(0))
        )
    }
}
