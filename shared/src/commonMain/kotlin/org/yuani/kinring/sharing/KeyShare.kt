package org.yuani.kinring.sharing

/**
 * One person's piece of a kit key, with enough context to explain itself.
 *
 * A bare [Share] is only a point on a polynomial. A [KeyShare] also records
 * which split it belongs to and how many pieces are needed, so the app can
 * say "2 of 3 gathered" or "these belong to different kits" without
 * attempting a recovery.
 *
 * @property splitId random identifier shared by every piece of one split.
 * @property threshold how many family shares are needed.
 * @property shareCount how many family shares were issued.
 * @property sealedRequired whether recovery also needs the sealed share.
 * @property index 1..[shareCount] for a family share, or [SEALED_INDEX]
 *   for the sealed share.
 */
class KeyShare(
    val splitId: Int,
    val threshold: Int,
    val shareCount: Int,
    val sealedRequired: Boolean,
    val index: Int,
    data: ByteArray,
) {
    private val bytes: ByteArray = data.copyOf()

    val data: ByteArray get() = bytes.copyOf()

    /** Number of key bytes this share covers. */
    val size: Int get() = bytes.size

    /** True for the sealed share, false for a family share. */
    val isSealed: Boolean get() = index == SEALED_INDEX

    init {
        require(threshold in Shamir.MIN_THRESHOLD..Shamir.MAX_SHARES) {
            "Threshold must be in ${Shamir.MIN_THRESHOLD}..${Shamir.MAX_SHARES}, was $threshold."
        }
        require(shareCount in threshold..Shamir.MAX_SHARES) {
            "Share count must be in $threshold..${Shamir.MAX_SHARES}, was $shareCount."
        }
        require(index in SEALED_INDEX..shareCount) {
            "Share index must be in $SEALED_INDEX..$shareCount, was $index."
        }
        require(index != SEALED_INDEX || sealedRequired) {
            "A sealed share can only belong to a split that requires one."
        }
        require(bytes.isNotEmpty()) { "Share data must not be empty." }
    }

    /** True when [other] was produced by the same split as this share. */
    fun belongsWith(other: KeyShare): Boolean =
        splitId == other.splitId &&
                threshold == other.threshold &&
                shareCount == other.shareCount &&
                sealedRequired == other.sealedRequired &&
                size == other.size

    override fun equals(other: Any?): Boolean =
        other is KeyShare && belongsWith(other) && index == other.index && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = 31 * (31 * splitId + index) + bytes.contentHashCode()

    /** Deliberately omits [data] so shares do not leak into logs. */
    override fun toString(): String {
        val role = if (isSealed) "sealed" else "$index of $shareCount"
        return "KeyShare($role, threshold=$threshold, sealedRequired=$sealedRequired)"
    }

    companion object {
        /** Index reserved for the sealed share; Shamir never uses x = 0. */
        const val SEALED_INDEX = 0
    }
}
