package org.yuani.kinring.platform

actual fun platformServices(): PlatformServices? = PlatformServices(
    cipher = JavaCryptoCipher(),
    random = JavaSecureRandom(),
    player = AudioTrackPlayer(),
)
