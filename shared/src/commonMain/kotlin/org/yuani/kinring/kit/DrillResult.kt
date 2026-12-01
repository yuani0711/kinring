package org.yuani.kinring.kit

/** The outcome of a recovery drill. */
enum class DrillResult {
    /** These shares rebuild the right key. The kit would open. */
    PASSED,

    /** More family shares, or the sealed share, are still needed. */
    INCOMPLETE,

    /** The shares do not all come from the same split. */
    MIXED_SHARES,

    /** The shares belong to a different kit than this file. */
    SHARES_FROM_ANOTHER_KIT,

    /** Enough shares were given but the key is wrong: a share is damaged. */
    FAILED,
}
