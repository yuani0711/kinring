package org.yuani.kinring.kit

import org.yuani.kinring.encoding.ByteReader
import org.yuani.kinring.encoding.ByteWriter
import org.yuani.kinring.kit.KitException.Reason

/**
 * Converts [KitContent] to and from bytes.
 *
 * The layout is a version byte followed by length-prefixed fields, all
 * integers big-endian:
 *
 *     version | ownerName | updatedAt (8) | entryCount (4)
 *     then per entry: category code (1) | title | body | recipient
 *
 * A string is its UTF-8 length (4) followed by the UTF-8 bytes.
 */
internal object KitContentCodec {
    private const val VERSION = 1

    fun encode(content: KitContent): ByteArray {
        val writer = ByteWriter()
        writer.writeByte(VERSION)
        writer.writeString(content.ownerName)
        writer.writeLong(content.updatedAtEpochSeconds)
        writer.writeInt(content.entries.size)
        for (entry in content.entries) {
            writer.writeByte(entry.category.code)
            writer.writeString(entry.title)
            writer.writeString(entry.body)
            writer.writeString(entry.recipient)
        }
        return writer.finish()
    }

    /** @throws KitException if [bytes] are not a well-formed kit content. */
    fun decode(bytes: ByteArray): KitContent {
        val reader = ByteReader(bytes)
        val version = reader.readByte() ?: corrupt()
        if (version != VERSION) throw KitException(Reason.UNSUPPORTED_VERSION)

        val ownerName = reader.readString() ?: corrupt()
        val updatedAt = reader.readLong() ?: corrupt()
        val count = reader.readInt() ?: corrupt()
        // Each entry takes at least 13 bytes, which bounds a believable count.
        if (count < 0 || count > reader.remaining / MIN_ENTRY_SIZE) corrupt()

        val entries = List(count) {
            val code = reader.readByte() ?: corrupt()
            val title = reader.readString() ?: corrupt()
            val body = reader.readString() ?: corrupt()
            val recipient = reader.readString() ?: corrupt()
            KitEntry(KitCategory.fromCode(code), title, body, recipient)
        }
        if (reader.remaining != 0) corrupt()
        return KitContent(ownerName, updatedAt, entries)
    }

    private const val MIN_ENTRY_SIZE = 1 + 3 * Int.SIZE_BYTES

    private fun corrupt(): Nothing = throw KitException(Reason.CORRUPT_CONTENT)
}
