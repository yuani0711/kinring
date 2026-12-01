package org.yuani.kinring.testing

import org.yuani.kinring.sharing.SecureRandomSource

internal class CountingRandom(private var state: Int = 7) : SecureRandomSource {
    override fun nextBytes(size: Int): ByteArray = ByteArray(size) {
        state = state * 1103515245 + 12345
        (state ushr 16).toByte()
    }
}
