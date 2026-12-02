package org.yuani.kinring.kit

/**
 * Thrown when a kit cannot be read or opened.
 *
 * @property reason what went wrong, so the UI can explain it plainly.
 */
class KitException(val reason: Reason) : Exception("Cannot open kit: $reason") {
    enum class Reason {
        /** The file is not a Kinring kit. */
        NOT_A_KIT,

        /** The kit was written by a newer version of the app. */
        UNSUPPORTED_VERSION,

        /** The file is shorter than a kit can be. */
        TRUNCATED,

        /** The shares do not all come from the same split. */
        MIXED_SHARES,

        /** The shares belong to a different kit than this file. */
        SHARES_FROM_ANOTHER_KIT,

        /** More family shares, or the sealed share, are still needed. */
        NOT_ENOUGH_SHARES,

        /** Authentication failed: a share is wrong or the file was altered. */
        WRONG_KEY,

        /** The kit decrypted but its contents could not be understood. */
        CORRUPT_CONTENT,

        /** A kit pasted as text has a missing or mistyped part. */
        DAMAGED_TEXT,

        /** Larger than any kit can be, or too much content for one kit. */
        TOO_LARGE,
    }
}
