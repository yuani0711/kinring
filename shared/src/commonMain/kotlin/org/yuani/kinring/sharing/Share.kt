package org.yuani.kinring.sharing

/**
 * One share of a split secret.
 *
 * @property index the x-coordinate this share was evaluated at, in 1..255.
 *   Index 0 is never used: the polynomial's value at 0 is the secret itself.
 * @property data one byte per secret byte; the same length as the secret.
 */
class Share(val index: Int, data: ByteArray) {
    private val bytes: ByteArray = data.copyOf()

    val data: ByteArray get() = bytes.copyOf()

    /** Number of secret bytes this share covers. */
    val size: Int get() = bytes.size

    init {
        require(index in MIN_INDEX..MAX_INDEX) {
            "Share index must be in $MIN_INDEX..$MAX_INDEX, was $index."
        }
        require(bytes.isNotEmpty()) { "Share data must not be empty." }
    }

    internal fun byteAt(position: Int): Int = bytes[position].toInt() and 0xFF

    override fun equals(other: Any?): Boolean =
        other is Share && index == other.index && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = 31 * index + bytes.contentHashCode()

    /** Deliberately omits [data] so shares do not leak into logs. */
    override fun toString(): String = "Share(index=$index, size=$size)"

    companion object {
        const val MIN_INDEX = 1
        const val MAX_INDEX = 255
    }
}
