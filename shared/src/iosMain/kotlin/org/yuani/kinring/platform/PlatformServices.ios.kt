package org.yuani.kinring.platform

import org.yuani.kinring.crypto.GcmCipher

/**
 * iOS: AES from CommonCrypto with the shared GCM mode around it, and
 * random bytes from the Security framework. Files and voice come later.
 */
actual fun platformServices(): PlatformServices? = PlatformServices(
    cipher = GcmCipher(CommonCryptoAes()),
    random = AppleSecureRandom(),
)
