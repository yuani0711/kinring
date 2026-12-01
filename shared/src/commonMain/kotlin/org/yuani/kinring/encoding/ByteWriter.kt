package org.yuani.kinring.encoding

/** Appends big-endian integers and length-prefixed data to a growing buffer. */
internal class ByteWriter(initialCapacity: Int = 256) {
    private var buffer = ByteArray(initialCapacity)
    private var size = 0

    fun writeByte(value: Int) {
        ensureRoom(1)
        buffer[size++] = value.toByte()
    }

    fun writeInt(value: Int) {
        for (shift in 24 downTo 0 step 8) writeByte(value ushr shift)
    }

    fun writeLong(value: Long) {
        for (shift in 56 downTo 0 step 8) writeByte((value ushr shift).toInt())
    }

    fun writeBytes(bytes: ByteArray) {
        ensureRoom(bytes.size)
        bytes.copyInto(buffer, size)
        size += bytes.size
    }

    /** Writes the UTF-8 length as an Int, then the UTF-8 bytes. */
    fun writeString(text: String) {
        val utf8 = text.encodeToByteArray()
        writeInt(utf8.size)
        writeBytes(utf8)
    }

    /** Returns a copy of what was written and clears the internal buffer. */
    fun finish(): ByteArray {
        val result = buffer.copyOf(size)
        buffer.fill(0)
        size = 0
        return result
    }

    private fun ensureRoom(extra: Int) {
        if (size + extra <= buffer.size) return
        val grown = buffer.copyOf(maxOf(buffer.size * 2, size + extra))
        buffer.fill(0)
        buffer = grown
    }
}
