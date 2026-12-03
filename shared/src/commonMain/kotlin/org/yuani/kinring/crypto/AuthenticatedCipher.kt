package org.yuani.kinring.crypto

/**
 * Authenticated encryption with associated data, provided by the platform.
 *
 * Every implementation must be AES-256-GCM with a 96-bit nonce and a
 * 128-bit tag appended to the ciphertext, so that a kit sealed on one
 * platform opens on any other.
 *
 * Kinring never implements AES itself. Each platform passes in a thin
 * wrapper around the operating system's own AES-GCM, or, where the system
 * offers AES to Kotlin but not the GCM mode (iOS), the system's AES inside
 * the shared [GcmCipher].
 *
 * The functions suspend because the browser's Web Crypto API is
 * asynchronous; on other platforms they return immediately.
 */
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
