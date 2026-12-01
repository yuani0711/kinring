package org.yuani.kinring.encoding

import org.yuani.kinring.encoding.InvalidShareCodeException.Reason
import org.yuani.kinring.sharing.KeyShare

/**
 * The text form of a [KeyShare]: what is printed on a card, typed in by
 * hand, or carried in a QR code.
 *
 * Layout before Base32 encoding, all integers big-endian:
 *
 * | Offset | Size | Field                                  |
 * |-------:|-----:|----------------------------------------|
 * |      0 |    1 | format version                         |
 * |      1 |    1 | flags; bit 0 = sealed share required   |
 * |      2 |    1 | threshold                              |
 * |      3 |    1 | number of family shares                |
 * |      4 |    1 | share index; 0 = the sealed share      |
 * |      5 |    4 | split identifier                       |
 * |      9 |    n | share bytes                            |
 * |  9 + n |    4 | CRC-32 of everything before it         |
 *
 * The result is written in groups of four symbols separated by hyphens.
 * A share of a 256-bit key is 72 symbols, 18 groups.
 */
object ShareCode {
    /** The only format version this build reads and writes. */
    const val VERSION = 1

    private const val GROUP_SIZE = 4
    private const val SEPARATOR = '-'
    private const val HEADER_SIZE = 9
    private const val CHECKSUM_SIZE = 4
    private const val FLAG_SEALED_REQUIRED = 0x01
    private const val KNOWN_FLAGS = FLAG_SEALED_REQUIRED

    /** Writes [share] as grouped, upper-case text. */
    fun encode(share: KeyShare): String {
        val data = share.data
        val body = ByteArray(HEADER_SIZE + data.size + CHECKSUM_SIZE)
        body[0] = VERSION.toByte()
        body[1] = (if (share.sealedRequired) FLAG_SEALED_REQUIRED else 0).toByte()
        body[2] = share.threshold.toByte()
        body[3] = share.shareCount.toByte()
        body[4] = share.index.toByte()
        putInt(body, 5, share.splitId)
        data.copyInto(body, HEADER_SIZE)
        val checksumOffset = HEADER_SIZE + data.size
        putInt(body, checksumOffset, Crc32.of(body, checksumOffset))
        data.fill(0)

        val symbols = CrockfordBase32.encode(body)
        body.fill(0)
        return symbols.chunked(GROUP_SIZE).joinToString(SEPARATOR.toString())
    }

    /**
     * Reads a share code.
     *
     * Hyphens and whitespace are ignored, case does not matter, and O, I
     * and L are read as the digits they resemble.
     *
     * @throws InvalidShareCodeException with the reason the text was rejected.
     */
    fun decode(text: String): KeyShare {
        val symbols = text.filterNot { it == SEPARATOR || it.isWhitespace() }
        if (symbols.isEmpty()) throw InvalidShareCodeException(Reason.EMPTY)
        if (!symbols.all(CrockfordBase32::isSymbol)) {
            throw InvalidShareCodeException(Reason.INVALID_CHARACTER)
        }

        val body = CrockfordBase32.decodeOrNull(symbols)
            ?: throw InvalidShareCodeException(Reason.WRONG_LENGTH)
        if (body.size <= HEADER_SIZE + CHECKSUM_SIZE) {
            throw InvalidShareCodeException(Reason.WRONG_LENGTH)
        }

        val checksumOffset = body.size - CHECKSUM_SIZE
        if (getInt(body, checksumOffset) != Crc32.of(body, checksumOffset)) {
            throw InvalidShareCodeException(Reason.CHECKSUM_MISMATCH)
        }
        if (unsigned(body[0]) != VERSION) {
            throw InvalidShareCodeException(Reason.UNSUPPORTED_VERSION)
        }

        val flags = unsigned(body[1])
        if (flags and KNOWN_FLAGS.inv() != 0) throw InvalidShareCodeException(Reason.MALFORMED)
        return try {
            KeyShare(
                splitId = getInt(body, 5),
                threshold = unsigned(body[2]),
                shareCount = unsigned(body[3]),
                sealedRequired = flags and FLAG_SEALED_REQUIRED != 0,
                index = unsigned(body[4]),
                data = body.copyOfRange(HEADER_SIZE, checksumOffset),
            )
        } catch (invalidField: IllegalArgumentException) {
            throw InvalidShareCodeException(Reason.MALFORMED)
        } finally {
            body.fill(0)
        }
    }

    private fun unsigned(byte: Byte): Int = byte.toInt() and 0xFF

    private fun putInt(target: ByteArray, offset: Int, value: Int) {
        for (i in 0 until Int.SIZE_BYTES) {
            target[offset + i] = (value ushr (Byte.SIZE_BITS * (Int.SIZE_BYTES - 1 - i))).toByte()
        }
    }

    private fun getInt(source: ByteArray, offset: Int): Int {
        var value = 0
        for (i in 0 until Int.SIZE_BYTES) {
            value = (value shl Byte.SIZE_BITS) or unsigned(source[offset + i])
        }
        return value
    }
}
