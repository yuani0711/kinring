package org.yuani.kinring.encoding

/**
 * Thrown when text cannot be read as a share code.
 *
 * @property reason what was wrong, so the UI can give a specific hint.
 */
class InvalidShareCodeException(val reason: Reason) :
    IllegalArgumentException("Invalid share code: $reason") {

    enum class Reason {
        /** Nothing was entered. */
        EMPTY,

        /** A character that never appears in a share code. */
        INVALID_CHARACTER,

        /** Too short, or symbols are missing or extra. */
        WRONG_LENGTH,

        /** Well-formed, but a symbol was mistyped or swapped. */
        CHECKSUM_MISMATCH,

        /** Written by a newer version of the app. */
        UNSUPPORTED_VERSION,

        /** The checksum matches but the contents make no sense. */
        MALFORMED,
    }
}
