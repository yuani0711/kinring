package org.yuani.kinring.encoding

/**
 * CRC-32 as used by zlib, PNG and Ethernet (reflected polynomial 0xEDB88320).
 *
 * It guards share codes against copying mistakes. It is an error-detecting
 * code, not a security measure: anyone can recompute it.
 */
internal object Crc32 {
    private const val POLYNOMIAL = 0xEDB88320.toInt()
    private const val BITS_PER_BYTE = 8

    /** Returns the CRC-32 of the first [length] bytes of [bytes]. */
    fun of(bytes: ByteArray, length: Int = bytes.size): Int {
        var crc = -1
        for (i in 0 until length) {
            crc = crc xor (bytes[i].toInt() and 0xFF)
            repeat(BITS_PER_BYTE) {
                crc = (crc ushr 1) xor (POLYNOMIAL and -(crc and 1))
            }
        }
        return crc.inv()
    }
}
