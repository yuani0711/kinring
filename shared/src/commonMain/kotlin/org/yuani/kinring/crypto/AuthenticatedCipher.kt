package org.yuani.kinring.crypto

interface AuthenticatedCipher {
    /**
     * Encrypts [plaintext] and authenticates it together with
     * [associatedData], which is not encrypted.
     *
     * A [nonce] must never be used twice with the same [key].
     *
     * @return the ciphertext followed by the [TAG_SIZE]-byte tag.
     */
    suspend fun seal(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray

    /**
     * Verifies and decrypts the output of [seal].
     *
     * @return the plaintext, or null if the key is wrong or anything was
     *   altered. A null result carries no partial plaintext.
     */
    suspend fun open(
        key: ByteArray,
        nonce: ByteArray,
        sealed: ByteArray,
        associatedData: ByteArray,
    ): ByteArray?

    companion object {
        const val KEY_SIZE = 32
        const val NONCE_SIZE = 12
        const val TAG_SIZE = 16
    }
}
