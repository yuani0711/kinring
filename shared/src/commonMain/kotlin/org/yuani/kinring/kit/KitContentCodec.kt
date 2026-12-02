package org.yuani.kinring.kit

import org.yuani.kinring.encoding.ByteReader
import org.yuani.kinring.encoding.ByteWriter
import org.yuani.kinring.kit.KitException.Reason
import org.yuani.kinring.voice.ImaAdpcm
import org.yuani.kinring.voice.VoiceNote

/**
 * Converts [KitContent] to and from bytes.
 *
 * The layout is a version byte followed by length-prefixed fields, all
 * integers big-endian:
 *
 *     version | ownerName | updatedAt (8) | entryCount (4)
 *     then per entry: category code (1) | title | body | recipient
 *     then, from version 2: hasVoice (1)
 *     and if it is 1: sampleRate (4) | sampleCount (4) | IMA ADPCM bytes
 *
 * A string is its UTF-8 length (4) followed by the UTF-8 bytes. Version 1
 * content, which has no voice block, is still read.
 */
internal object KitContentCodec {
    private const val VERSION = 2
    private const val FIRST_VERSION = 1
    private const val MAX_VOICE_SECONDS = 600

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
        val voice = content.voice
        if (voice == null) {
            writer.writeByte(0)
        } else {
            writer.writeByte(1)
            writer.writeInt(voice.sampleRate)
            writer.writeInt(voice.sampleCount)
            writer.writeBytes(voice.encoded)
        }
        return writer.finish()
    }

    /** @throws KitException if [bytes] are not a well-formed kit content. */
    fun decode(bytes: ByteArray): KitContent {
        val reader = ByteReader(bytes)
        val version = reader.readByte() ?: corrupt()
        if (version !in FIRST_VERSION..VERSION) throw KitException(Reason.UNSUPPORTED_VERSION)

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
        val voice = if (version >= 2) readVoice(reader) else null
        if (reader.remaining != 0) corrupt()
        return KitContent(ownerName, updatedAt, entries, voice)
    }

    private fun readVoice(reader: ByteReader): VoiceNote? {
        when (reader.readByte() ?: corrupt()) {
            0 -> return null
            1 -> Unit
            else -> corrupt()
        }
        val sampleRate = reader.readInt() ?: corrupt()
        val sampleCount = reader.readInt() ?: corrupt()
        if (sampleRate !in VoiceNote.MIN_SAMPLE_RATE..VoiceNote.MAX_SAMPLE_RATE) corrupt()
        if (sampleCount < 0 || sampleCount.toLong() > sampleRate.toLong() * MAX_VOICE_SECONDS) corrupt()
        val encoded = reader.readBytes(ImaAdpcm.encodedSize(sampleCount)) ?: corrupt()
        return VoiceNote(sampleRate, sampleCount, encoded)
    }

    private const val MIN_ENTRY_SIZE = 1 + 3 * Int.SIZE_BYTES

    private fun corrupt(): Nothing = throw KitException(Reason.CORRUPT_CONTENT)
}
