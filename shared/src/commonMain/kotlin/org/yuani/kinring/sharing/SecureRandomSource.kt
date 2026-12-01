package org.yuani.kinring.sharing

/**
 * A source of cryptographically secure random bytes.
 */
fun interface SecureRandomSource {
    /** Returns [size] fresh random bytes. */
    fun nextBytes(size: Int): ByteArray
}
