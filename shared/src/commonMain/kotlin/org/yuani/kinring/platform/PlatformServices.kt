package org.yuani.kinring.platform

import org.yuani.kinring.crypto.AuthenticatedCipher
import org.yuani.kinring.sharing.SecureRandomSource

/**
 * The two things the shared code needs from the operating system.
 *
 * @property cipher the platform's AES-256-GCM.
 * @property random the platform's secure random generator.
 */
class PlatformServices(
    val cipher: AuthenticatedCipher,
    val random: SecureRandomSource,
)

/**
 * Returns this platform's services, or null on a platform whose cipher
 * has not been wired up yet. The app shows a notice instead of a
 * broken screen in that case.
 */
expect fun platformServices(): PlatformServices?
