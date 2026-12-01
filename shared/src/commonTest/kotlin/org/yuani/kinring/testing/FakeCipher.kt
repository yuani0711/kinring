package org.yuani.kinring.testing

import org.yuani.kinring.crypto.AuthenticatedCipher
import org.yuani.kinring.crypto.AuthenticatedCipher.Companion.TAG_SIZE

internal class FakeCipher : AuthenticatedCipher {
    override suspend fun seal(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray {
        val stream = expand(listOf(key, nonce), plaintext.size)
        val body = ByteArray(plaintext.size) { (plaintext[it].toInt() xor stream[it].toInt()).toByte() }
        return body + expand(listOf(key, nonce, associatedData, body), TAG_SIZE)
    }

    override suspend fun open(
        key: ByteArray,
        nonce: ByteArray,
        sealed: ByteArray,
        associatedData: ByteArray,
    ): ByteArray? {
        if (sealed.size < TAG_SIZE) return null
        val body = sealed.copyOf(sealed.size - TAG_SIZE)
        val tag = sealed.copyOfRange(sealed.size - TAG_SIZE, sealed.size)
        if (!tag.contentEquals(expand(listOf(key, nonce, associatedData, body), TAG_SIZE))) return null
        val stream = expand(listOf(key, nonce), body.size)
        return ByteArray(body.size) { (body[it].toInt() xor stream[it].toInt()).toByte() }
    }

    /** Stretches [parts] into [size] pseudo-random bytes with FNV-1a. */
    private fun expand(parts: List<ByteArray>, size: Int): ByteArray {
        var seed = FNV_OFFSET
        for (part in parts) {
            seed = mix(seed, part.size.toLong())
            for (byte in part) seed = mix(seed, byte.toLong() and 0xFF)
        }
        return ByteArray(size) { index ->
            val word = mix(mix(seed, index.toLong() / Long.SIZE_BYTES), 0x9E)
            (word ushr (8 * (index % Long.SIZE_BYTES))).toByte()
        }
    }

    private fun mix(state: Long, value: Long): Long {
        var next = (state xor value) * FNV_PRIME
        next = next xor (next ushr 29)
        return next * FNV_PRIME
    }

    private companion object {
        const val FNV_OFFSET = -0x340d631b7bdddcdbL
        const val FNV_PRIME = 0x100000001b3L
    }
}
