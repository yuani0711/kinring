package org.yuani.kinring.platform

import org.yuani.kinring.crypto.AuthenticatedCipher
import org.yuani.kinring.sharing.SecureRandomSource

/**
 * What the shared code needs from the operating system.
 *
 * @property cipher the platform's AES-256-GCM.
 * @property random the platform's secure random generator.
 * @property files saving and opening files; null where that is not wired
 *   up yet, in which case the app hides those buttons.
 * @property recorder the microphone, for a voice message; null where
 *   recording is not wired up yet.
 * @property player the speaker, for playing a voice message back.
 */
class PlatformServices(
    val cipher: AuthenticatedCipher,
    val random: SecureRandomSource,
    val files: FileAccess? = null,
    val recorder: VoiceRecorder? = null,
    val player: VoicePlayer? = null,
)

/**
 * Returns this platform's services, or null on a platform whose cipher
 * has not been wired up yet. The app shows a notice instead of a
 * broken screen in that case.
 */
expect fun platformServices(): PlatformServices?
