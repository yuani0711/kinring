package org.yuani.kinring.kit

import org.yuani.kinring.crypto.AuthenticatedCipher
import org.yuani.kinring.crypto.AuthenticatedCipher.Companion.KEY_SIZE
import org.yuani.kinring.crypto.AuthenticatedCipher.Companion.NONCE_SIZE
import org.yuani.kinring.crypto.AuthenticatedCipher.Companion.TAG_SIZE
import org.yuani.kinring.kit.KitException.Reason
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.sharing.KeySplitter
import org.yuani.kinring.sharing.MismatchedSharesException
import org.yuani.kinring.sharing.SecureRandomSource

/**
 * Creates, opens and drills kits.
 *
 * Kit file layout, all integers big-endian:
 *
 * | Offset | Size | Field                                              |
 * |-------:|-----:|----------------------------------------------------|
 * |      0 |    4 | magic "KINR"                                       |
 * |      4 |    1 | format version                                     |
 * |      5 |    4 | split identifier                                   |
 * |      9 |   12 | content nonce                                      |
 * |     21 |   12 | check nonce                                        |
 * |     33 |   16 | check tag: proves a key is right, reveals nothing  |
 * |     49 |    n | sealed content, padded, followed by its tag        |
 *
 * The check tag is the authentication tag of an empty message under the
 * kit key. A drill verifies it and never decrypts the content.
 *
 * The content is authenticated together with the whole header, so
 * changing any byte of the file makes opening fail.
 *
 * @param cipher the platform's AES-256-GCM.
 * @param random the platform's secure random generator.
 */
class KitVault(
    private val cipher: AuthenticatedCipher,
    private val random: SecureRandomSource,
) {
    /**
     * Encrypts [content] under a fresh random key and splits that key.
     *
     * @param threshold how many family shares are needed to open the kit.
     * @param shareCount how many family shares to issue.
     * @param withSealedShare whether opening must also need a sealed share.
     */
    suspend fun create(
        content: KitContent,
        threshold: Int,
        shareCount: Int,
        withSealedShare: Boolean,
    ): CreatedKit {
        val key = draw(KEY_SIZE)
        val shares = KeySplitter.split(key, threshold, shareCount, withSealedShare, random)
        val kitFile = seal(content, key, shares.first().splitId)
        return CreatedKit(kitFile, shares, key, content)
    }

    /**
     * Re-encrypts changed [content] under the existing [ownerKey], so the
     * shares already handed out keep working.
     *
     * Fresh nonces are drawn on every call, which is what makes reusing
     * the key safe.
     */
    suspend fun update(content: KitContent, ownerKey: ByteArray, splitId: Int): ByteArray {
        require(ownerKey.size == KEY_SIZE) { "Owner key must be $KEY_SIZE bytes." }
        return seal(content, ownerKey, splitId)
    }

    /**
     * Reads the unencrypted header of [kitFile].
     *
     * @throws KitException if the file is not a kit this version can read.
     */
    fun inspect(kitFile: ByteArray): KitHeader {
        if (kitFile.size > MAX_KIT_BYTES) throw KitException(Reason.TOO_LARGE)
        if (kitFile.size < MAGIC.size || !kitFile.copyOf(MAGIC.size).contentEquals(MAGIC)) {
            throw KitException(Reason.NOT_A_KIT)
        }
        if (kitFile.size <= VERSION_OFFSET) throw KitException(Reason.TRUNCATED)
        val version = kitFile[VERSION_OFFSET].toInt() and 0xFF
        if (version != VERSION) throw KitException(Reason.UNSUPPORTED_VERSION)
        if (kitFile.size < HEADER_SIZE + TAG_SIZE) throw KitException(Reason.TRUNCATED)
        return KitHeader(version, readInt(kitFile, SPLIT_ID_OFFSET))
    }

    /**
     * Checks whether [shares] would open [kitFile], without decrypting it.
     *
     * Families can run this at any time to confirm that recovery works.
     *
     * @throws KitException only if [kitFile] itself is unreadable.
     */
    suspend fun drill(kitFile: ByteArray, shares: List<KeyShare>): DrillResult {
        val header = inspect(kitFile)
        val key = when (val outcome = rebuildKey(header, shares)) {
            is KeyOutcome.Rebuilt -> outcome.key
            is KeyOutcome.Refused -> return when (outcome.reason) {
                Reason.MIXED_SHARES -> DrillResult.MIXED_SHARES
                Reason.SHARES_FROM_ANOTHER_KIT -> DrillResult.SHARES_FROM_ANOTHER_KIT
                else -> DrillResult.INCOMPLETE
            }
        }
        val passed = keyMatches(kitFile, key)
        key.fill(0)
        return if (passed) DrillResult.PASSED else DrillResult.FAILED
    }

    /**
     * Rebuilds the key from [shares] and decrypts [kitFile].
     *
     * @throws KitException with the reason opening was not possible.
     */
    suspend fun open(kitFile: ByteArray, shares: List<KeyShare>): KitContent {
        val header = inspect(kitFile)
        val key = when (val outcome = rebuildKey(header, shares)) {
            is KeyOutcome.Rebuilt -> outcome.key
            is KeyOutcome.Refused -> throw KitException(outcome.reason)
        }
        val padded = cipher.open(
            key = key,
            nonce = kitFile.copyOfRange(CONTENT_NONCE_OFFSET, CHECK_NONCE_OFFSET),
            sealed = kitFile.copyOfRange(HEADER_SIZE, kitFile.size),
            associatedData = kitFile.copyOf(HEADER_SIZE),
        )
        key.fill(0)
        if (padded == null) throw KitException(Reason.WRONG_KEY)

        val plain = unpad(padded)
        padded.fill(0)
        if (plain == null) throw KitException(Reason.CORRUPT_CONTENT)
        return try {
            KitContentCodec.decode(plain)
        } finally {
            plain.fill(0)
        }
    }

    private suspend fun seal(content: KitContent, key: ByteArray, splitId: Int): ByteArray {
        val header = ByteArray(HEADER_SIZE)
        MAGIC.copyInto(header)
        header[VERSION_OFFSET] = VERSION.toByte()
        writeInt(header, SPLIT_ID_OFFSET, splitId)
        draw(NONCE_SIZE).copyInto(header, CONTENT_NONCE_OFFSET)
        draw(NONCE_SIZE).copyInto(header, CHECK_NONCE_OFFSET)

        val checkTag = cipher.seal(
            key = key,
            nonce = header.copyOfRange(CHECK_NONCE_OFFSET, CHECK_TAG_OFFSET),
            plaintext = ByteArray(0),
            associatedData = checkContext(header),
        )
        check(checkTag.size == TAG_SIZE) { "Cipher returned a ${checkTag.size}-byte tag." }
        checkTag.copyInto(header, CHECK_TAG_OFFSET)

        val encoded = KitContentCodec.encode(content)
        val padded = pad(encoded)
        encoded.fill(0)
        if (HEADER_SIZE + padded.size + TAG_SIZE > MAX_KIT_BYTES) {
            padded.fill(0)
            throw KitException(Reason.TOO_LARGE)
        }
        val sealed = cipher.seal(
            key = key,
            nonce = header.copyOfRange(CONTENT_NONCE_OFFSET, CHECK_NONCE_OFFSET),
            plaintext = padded,
            associatedData = header,
        )
        padded.fill(0)
        return header + sealed
    }

    private fun rebuildKey(header: KitHeader, shares: List<KeyShare>): KeyOutcome {
        if (shares.isEmpty()) return KeyOutcome.Refused(Reason.NOT_ENOUGH_SHARES)
        val progress = try {
            KeySplitter.progress(shares)
        } catch (mismatch: MismatchedSharesException) {
            return KeyOutcome.Refused(Reason.MIXED_SHARES)
        }
        if (shares.first().splitId != header.splitId) {
            return KeyOutcome.Refused(Reason.SHARES_FROM_ANOTHER_KIT)
        }
        if (!progress.isComplete) return KeyOutcome.Refused(Reason.NOT_ENOUGH_SHARES)

        val key = KeySplitter.recover(shares)
        // A key of the wrong length cannot be this kit's key.
        if (key.size != KEY_SIZE) return KeyOutcome.Refused(Reason.SHARES_FROM_ANOTHER_KIT)
        return KeyOutcome.Rebuilt(key)
    }

    private suspend fun keyMatches(kitFile: ByteArray, key: ByteArray): Boolean {
        val header = kitFile.copyOf(HEADER_SIZE)
        val opened = cipher.open(
            key = key,
            nonce = header.copyOfRange(CHECK_NONCE_OFFSET, CHECK_TAG_OFFSET),
            sealed = header.copyOfRange(CHECK_TAG_OFFSET, HEADER_SIZE),
            associatedData = checkContext(header),
        )
        return opened != null
    }

    /** Binds the check tag to this kit's identity and to its purpose. */
    private fun checkContext(header: ByteArray): ByteArray =
        CHECK_LABEL + header.copyOf(CONTENT_NONCE_OFFSET)

    private fun draw(size: Int): ByteArray {
        val bytes = random.nextBytes(size)
        check(bytes.size == size) { "Random source returned ${bytes.size} bytes, expected $size." }
        return bytes
    }

    private sealed interface KeyOutcome {
        class Rebuilt(val key: ByteArray) : KeyOutcome
        class Refused(val reason: Reason) : KeyOutcome
    }

    internal companion object {
        const val VERSION = 1

        /** Written content is padded to a multiple of this, hiding its exact length. */
        const val PADDING_BLOCK = 1024

        /**
         * Content larger than [LARGE_CONTENT] holds a voice message, and is
         * padded to a multiple of this instead: one minute of voice. The
         * file's size then tells only roughly how many minutes there are.
         */
        const val VOICE_PADDING_BLOCK = 480_000
        const val LARGE_CONTENT = 64 * 1024

        /**
         * The largest kit file accepted: room for ten minutes of voice and a
         * great deal of text. Files are checked against it before anything
         * else, so a huge file cannot exhaust memory.
         */
        const val MAX_KIT_BYTES = 8 * 1024 * 1024

        private val MAGIC = "KINR".encodeToByteArray()
        private val CHECK_LABEL = "kinring-check-v1".encodeToByteArray()

        private const val VERSION_OFFSET = 4
        private const val SPLIT_ID_OFFSET = 5
        private const val CONTENT_NONCE_OFFSET = 9
        private const val CHECK_NONCE_OFFSET = CONTENT_NONCE_OFFSET + NONCE_SIZE
        private const val CHECK_TAG_OFFSET = CHECK_NONCE_OFFSET + NONCE_SIZE
        const val HEADER_SIZE = CHECK_TAG_OFFSET + TAG_SIZE

        /** Prefixes the true length, then pads with zeros to a full block. */
        fun pad(content: ByteArray): ByteArray {
            val used = Int.SIZE_BYTES + content.size
            val block = if (used > LARGE_CONTENT) VOICE_PADDING_BLOCK else PADDING_BLOCK
            val padded = ByteArray((used + block - 1) / block * block)
            writeInt(padded, 0, content.size)
            content.copyInto(padded, Int.SIZE_BYTES)
            return padded
        }

        /** Reverses [pad]; null if the length prefix is impossible. */
        fun unpad(padded: ByteArray): ByteArray? {
            if (padded.size < Int.SIZE_BYTES) return null
            val length = readInt(padded, 0)
            if (length < 0 || length > padded.size - Int.SIZE_BYTES) return null
            return padded.copyOfRange(Int.SIZE_BYTES, Int.SIZE_BYTES + length)
        }

        private fun writeInt(target: ByteArray, offset: Int, value: Int) {
            for (i in 0 until Int.SIZE_BYTES) {
                target[offset + i] = (value ushr (8 * (Int.SIZE_BYTES - 1 - i))).toByte()
            }
        }

        private fun readInt(source: ByteArray, offset: Int): Int {
            var value = 0
            for (i in 0 until Int.SIZE_BYTES) {
                value = (value shl 8) or (source[offset + i].toInt() and 0xFF)
            }
            return value
        }
    }
}
