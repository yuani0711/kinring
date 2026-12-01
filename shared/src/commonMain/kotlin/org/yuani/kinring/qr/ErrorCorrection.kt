package org.yuani.kinring.qr

/**
 * How much damage a QR code can absorb, at the cost of size.
 *
 * @property formatBits the two-bit value stored in the code's format field.
 */
enum class ErrorCorrection(internal val formatBits: Int) {
    /** Recovers about 7% of the code. */
    LOW(1),

    /** Recovers about 15%. The default for printed cards. */
    MEDIUM(0),

    /** Recovers about 25%. */
    QUARTILE(3),

    /** Recovers about 30%. */
    HIGH(2),
}
