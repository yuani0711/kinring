package org.yuani.kinring.encoding

internal class ByteReader(private val bytes: ByteArray, private var position: Int = 0) {
    val remaining: Int get() = bytes.size - position

    fun readByte(): Int? {
        if (remaining < 1) return null
        return bytes[position++].toInt() and 0xFF
    }

    fun readInt(): Int? {
        if (remaining < Int.SIZE_BYTES) return null
        var value = 0
        repeat(Int.SIZE_BYTES) { value = (value shl 8) or (bytes[position++].toInt() and 0xFF) }
        return value
    }

    fun readLong(): Long? {
        if (remaining < Long.SIZE_BYTES) return null
        var value = 0L
        repeat(Long.SIZE_BYTES) { value = (value shl 8) or (bytes[position++].toLong() and 0xFF) }
        return value
    }

    fun readBytes(count: Int): ByteArray? {
        if (count < 0 || count > remaining) return null
        val result = bytes.copyOfRange(position, position + count)
        position += count
        return result
    }

    fun readString(): String? {
        val length = readInt() ?: return null
        val utf8 = readBytes(length) ?: return null
        return try {
            utf8.decodeToString(throwOnInvalidSequence = true)
        } catch (invalidUtf8: CharacterCodingException) {
            null
        }
    }
}
