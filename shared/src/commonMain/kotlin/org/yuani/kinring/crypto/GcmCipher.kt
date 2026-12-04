package org.yuani.kinring.crypto

import org.yuani.kinring.crypto.AuthenticatedCipher.Companion.KEY_SIZE
import org.yuani.kinring.crypto.AuthenticatedCipher.Companion.NONCE_SIZE
import org.yuani.kinring.crypto.AuthenticatedCipher.Companion.TAG_SIZE

/**
 * AES-256-GCM, following NIST SP 800-38D, for platforms whose own
 * cryptography offers the AES block cipher to Kotlin but not the GCM mode
 * (iOS: CommonCrypto has AES, while AES-GCM lives in the Swift-only
 * CryptoKit).
 *
 * The AES itself always comes from the platform; this class adds only the
 * counter mode and the GHASH authenticator around it. It is checked on the
 * JVM against the GCM specification's test cases and against the JDK's
 * own AES-GCM, so the same code that runs on iOS is the code that was
 * verified.
 *
 * GHASH multiplies in GF(2^128) bit by bit with masks rather than
 * branches or tables, so its timing does not depend on the data.
 */
class GcmCipher(private val aes: AesBlockCipher) : AuthenticatedCipher {
    override suspend fun seal(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray = withBlockCipher(key, nonce) { block ->
        val counter = initialCounter(nonce)
        val ciphertext = ctr(block, counter, plaintext)
        val tag = tag(block, counter, associatedData, ciphertext)
        ciphertext + tag
    }

    override suspend fun open(
        key: ByteArray,
        nonce: ByteArray,
        sealed: ByteArray,
        associatedData: ByteArray,
    ): ByteArray? = withBlockCipher(key, nonce) { block ->
        if (sealed.size < TAG_SIZE) return@withBlockCipher null
        val ciphertext = sealed.copyOfRange(0, sealed.size - TAG_SIZE)
        val counter = initialCounter(nonce)
        val expected = tag(block, counter, associatedData, ciphertext)
        // Check the tag before decrypting anything, in constant time.
        var difference = 0
        for (i in 0 until TAG_SIZE) difference =
            difference or (expected[i].toInt() xor sealed[ciphertext.size + i].toInt())
        if (difference != 0) null else ctr(block, counter, ciphertext)
    }

    private inline fun <T> withBlockCipher(key: ByteArray, nonce: ByteArray, use: (AesBlockEncryptor) -> T): T {
        require(key.size == KEY_SIZE) { "Key must be $KEY_SIZE bytes, was ${key.size}." }
        require(nonce.size == NONCE_SIZE) { "Nonce must be $NONCE_SIZE bytes, was ${nonce.size}." }
        val block = aes.forKey(key)
        try {
            return use(block)
        } finally {
            block.close()
        }
    }

    /** J0: the nonce followed by a 32-bit counter of 1. */
    private fun initialCounter(nonce: ByteArray): ByteArray = ByteArray(BLOCK).also {
        nonce.copyInto(it)
        it[BLOCK - 1] = 1
    }

    /** Counter mode starting from the block after [initial]. */
    private fun ctr(block: AesBlockEncryptor, initial: ByteArray, input: ByteArray): ByteArray {
        val output = ByteArray(input.size)
        val counter = initial.copyOf()
        var offset = 0
        while (offset < input.size) {
            increment(counter)
            val stream = block.encrypt(counter)
            val end = minOf(offset + BLOCK, input.size)
            for (i in offset until end) output[i] = (input[i].toInt() xor stream[i - offset].toInt()).toByte()
            offset = end
        }
        return output
    }

    /** Adds one to the last 32 bits of [counter], wrapping round. */
    private fun increment(counter: ByteArray) {
        for (i in BLOCK - 1 downTo BLOCK - 4) {
            counter[i] = (counter[i] + 1).toByte()
            if (counter[i] != 0.toByte()) return
        }
    }

    /** The tag: GHASH of the data and lengths, masked with E(K, J0). */
    private fun tag(block: AesBlockEncryptor, initial: ByteArray, aad: ByteArray, ciphertext: ByteArray): ByteArray {
        val hash = Ghash(block.encrypt(ByteArray(BLOCK)))
        hash.update(aad)
        hash.update(ciphertext)
        hash.lengths(aad.size.toLong() * 8, ciphertext.size.toLong() * 8)
        val mask = block.encrypt(initial)
        return ByteArray(TAG_SIZE) { (hash.result[it].toInt() xor mask[it].toInt()).toByte() }
    }

    /** GHASH under the hash key [h], absorbing data in zero-padded blocks. */
    private class Ghash(h: ByteArray) {
        private val hHigh = h.longAt(0)
        private val hLow = h.longAt(8)
        private var high = 0L
        private var low = 0L

        fun update(data: ByteArray) {
            var offset = 0
            while (offset < data.size) {
                val chunk = ByteArray(BLOCK)
                data.copyInto(chunk, 0, offset, minOf(offset + BLOCK, data.size))
                absorb(chunk.longAt(0), chunk.longAt(8))
                offset += BLOCK
            }
        }

        fun lengths(aadBits: Long, ciphertextBits: Long) = absorb(aadBits, ciphertextBits)

        val result: ByteArray
            get() = ByteArray(BLOCK).also {
                for (i in 0 until 8) {
                    it[i] = (high ushr (56 - 8 * i)).toByte()
                    it[8 + i] = (low ushr (56 - 8 * i)).toByte()
                }
            }

        private fun absorb(blockHigh: Long, blockLow: Long) {
            val xHigh = high xor blockHigh
            val xLow = low xor blockLow
            // Multiply X by H in GF(2^128), most significant bit first.
            var zHigh = 0L
            var zLow = 0L
            var vHigh = hHigh
            var vLow = hLow
            for (i in 0 until 128) {
                val word = if (i < 64) xHigh else xLow
                val bit = (word ushr (63 - (i and 63))) and 1L
                val take = -bit
                zHigh = zHigh xor (vHigh and take)
                zLow = zLow xor (vLow and take)
                val reduce = -(vLow and 1L)
                vLow = (vLow ushr 1) or (vHigh shl 63)
                vHigh = (vHigh ushr 1) xor (REDUCTION and reduce)
            }
            high = zHigh
            low = zLow
        }
    }

    private companion object {
        const val BLOCK = 16

        /** The GCM polynomial, x^128 + x^7 + x^2 + x + 1, in GHASH's bit order. */
        const val REDUCTION = -0x1f00000000000000L // 0xE100000000000000

        fun ByteArray.longAt(offset: Int): Long {
            var value = 0L
            for (i in 0 until 8) value = (value shl 8) or (this[offset + i].toLong() and 0xFF)
            return value
        }
    }
}
