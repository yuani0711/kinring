@file:OptIn(ExperimentalForeignApi::class)

package org.yuani.kinring.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import org.yuani.kinring.sharing.SecureRandomSource
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

/** Random bytes from Apple's Security framework (`SecRandomCopyBytes`). */
internal class AppleSecureRandom : SecureRandomSource {
    override fun nextBytes(size: Int): ByteArray {
        val bytes = ByteArray(size)
        if (size == 0) return bytes
        val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) }
        check(status.toInt() == errSecSuccess.toInt()) { "SecRandomCopyBytes failed with status $status." }
        return bytes
    }
}
