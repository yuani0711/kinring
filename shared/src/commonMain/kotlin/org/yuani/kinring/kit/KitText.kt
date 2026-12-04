package org.yuani.kinring.kit

import org.yuani.kinring.encoding.Crc32
import org.yuani.kinring.encoding.CrockfordBase32
import org.yuani.kinring.kit.KitException.Reason

/**
 * A kit file written as plain text, so it can travel anywhere text can:
 * a message, an email, a note, the clipboard between a computer and a
 * phone. No platform needs a file picker for this to work.
 *
 * ```
 * KINRING KIT 1
 * 2T0J4-...      (Crockford Base32, 64 symbols a line)
 * END
 * ```
 *
 * A CRC-32 of the file is appended before encoding, so a line lost while
 * copying is reported as damaged text instead of a confusing failure to
 * open. The text is as safe to share as the file: it is the same locked
 * kit, and it opens only with enough cards.
 */
object KitText {
    const val FIRST_LINE = "KINRING KIT 1"
    const val LAST_LINE = "END"
    private const val SYMBOLS_PER_LINE = 64
    private const val CHECKSUM_SIZE = 4

    /** Symbols in the text of the largest possible kit, with its checksum. */
    private const val MAX_SYMBOLS = ((KitVault.MAX_KIT_BYTES + CHECKSUM_SIZE) * 8 + 4) / 5

    fun encode(kitFile: ByteArray): String {
        val checksum = Crc32.of(kitFile)
        val withChecksum = kitFile + ByteArray(CHECKSUM_SIZE) { (checksum ushr (24 - 8 * it)).toByte() }
        val body = CrockfordBase32.encode(withChecksum).chunked(SYMBOLS_PER_LINE).joinToString("\n")
        return "$FIRST_LINE\n$body\n$LAST_LINE\n"
    }

    /** True if [text] looks like a kit in text form, for deciding how to read a paste. */
    fun looksLikeKit(text: String): Boolean =
        text.lineSequence().any { it.trim().equals(FIRST_LINE, ignoreCase = true) }

    /**
     * Reads a kit written by [encode]. Text around it, blank lines,
     * spaces, hyphens and lower case are all tolerated.
     *
     * @throws KitException with [Reason.NOT_A_KIT] if there is no kit in
     *   [text], or [Reason.DAMAGED_TEXT] if part of it is missing or wrong.
     */
    fun decode(text: String): ByteArray {
        val lines = text.lines().map { it.trim() }
        val start = lines.indexOfFirst { it.equals(FIRST_LINE, ignoreCase = true) }
        if (start < 0) throw KitException(Reason.NOT_A_KIT)
        val symbols = StringBuilder()
        for (line in lines.drop(start + 1)) {
            if (line.equals(LAST_LINE, ignoreCase = true)) break
            for (char in line) if (!char.isWhitespace() && char != '-') symbols.append(char)
            if (symbols.length > MAX_SYMBOLS) throw KitException(Reason.TOO_LARGE)
        }
        val bytes = CrockfordBase32.decodeOrNull(symbols.toString()) ?: throw KitException(Reason.DAMAGED_TEXT)
        if (bytes.size <= CHECKSUM_SIZE) throw KitException(Reason.DAMAGED_TEXT)
        val kitFile = bytes.copyOf(bytes.size - CHECKSUM_SIZE)
        var stored = 0
        for (index in kitFile.size until bytes.size) stored = (stored shl 8) or (bytes[index].toInt() and 0xFF)
        if (stored != Crc32.of(kitFile)) throw KitException(Reason.DAMAGED_TEXT)
        return kitFile
    }
}
