package org.yuani.kinring.crypto

/**
 * The raw AES block permutation, from a platform that offers AES but not
 * AES-GCM to Kotlin. [GcmCipher] builds the mode on top of it.
 */
fun interface AesBlockCipher {
    /** Prepares [key] (16, 24 or 32 bytes) for encrypting single blocks. */
    fun forKey(key: ByteArray): AesBlockEncryptor
}

/** AES with one key, applied to single 16-byte blocks. */
interface AesBlockEncryptor {
    /** Encrypts exactly one 16-byte [block] and returns the result. */
    fun encrypt(block: ByteArray): ByteArray

    /** Forgets the key. */
    fun close()
}
