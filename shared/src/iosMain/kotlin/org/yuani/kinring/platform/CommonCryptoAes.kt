@file:OptIn(ExperimentalForeignApi::class)

package org.yuani.kinring.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import org.yuani.kinring.crypto.AesBlockCipher
import org.yuani.kinring.crypto.AesBlockEncryptor
import platform.CoreCrypto.CCCrypt
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCEncrypt
import platform.CoreCrypto.kCCOptionECBMode
import platform.CoreCrypto.kCCSuccess
import platform.posix.size_tVar

/**
 * The AES block cipher from Apple's CommonCrypto, one 16-byte block at a
 * time. [org.yuani.kinring.crypto.GcmCipher] builds AES-GCM on top of it,
 * because Apple's own AES-GCM is in CryptoKit, which only Swift can call.
 */
internal class CommonCryptoAes : AesBlockCipher {
    override fun forKey(key: ByteArray): AesBlockEncryptor = Encryptor(key.copyOf())

    private class Encryptor(private val key: ByteArray) : AesBlockEncryptor {
        override fun encrypt(block: ByteArray): ByteArray {
            require(block.size == BLOCK) { "AES works on $BLOCK-byte blocks, was ${block.size}." }
            val output = ByteArray(BLOCK)
            val status = memScoped {
                val moved = alloc<size_tVar>()
                key.usePinned { pinnedKey ->
                    block.usePinned { input ->
                        output.usePinned { out ->
                            CCCrypt(
                                kCCEncrypt.convert(),
                                kCCAlgorithmAES.convert(),
                                kCCOptionECBMode.convert(),
                                pinnedKey.addressOf(0),
                                key.size.convert(),
                                null,
                                input.addressOf(0),
                                BLOCK.convert(),
                                out.addressOf(0),
                                BLOCK.convert(),
                                moved.ptr,
                            )
                        }
                    }
                }
            }
            check(status.toInt() == kCCSuccess.toInt()) { "CommonCrypto AES failed with status $status." }
            return output
        }

        override fun close() = key.fill(0)
    }

    private companion object {
        const val BLOCK = 16
    }
}
