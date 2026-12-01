package org.yuani.kinring.sharing

/**
 * How close a set of shares is to rebuilding the key.
 *
 * @property sharesHeld distinct family shares gathered so far.
 * @property sharesNeeded the threshold.
 * @property sealedShareNeeded whether this split uses a sealed share.
 * @property sealedShareHeld whether the sealed share has been gathered.
 */
class RecoveryProgress(
    val sharesHeld: Int,
    val sharesNeeded: Int,
    val sealedShareNeeded: Boolean,
    val sealedShareHeld: Boolean,
) {
    /** Family shares still to be gathered; never negative. */
    val sharesMissing: Int get() = (sharesNeeded - sharesHeld).coerceAtLeast(0)

    /** True when the sealed share is required but not yet gathered. */
    val sealedShareMissing: Boolean get() = sealedShareNeeded && !sealedShareHeld

    /** True when recovery can be attempted. */
    val isComplete: Boolean get() = sharesMissing == 0 && !sealedShareMissing
}
