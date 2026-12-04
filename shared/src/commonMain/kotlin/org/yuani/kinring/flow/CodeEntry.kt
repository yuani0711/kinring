package org.yuani.kinring.flow

import org.yuani.kinring.encoding.InvalidShareCodeException
import org.yuani.kinring.encoding.ShareCode

/**
 * Turns what a person types or pastes into card codes, one at a time.
 *
 * The screen keeps a list of entered codes and a small input. Whenever the
 * input changes, [absorb] takes out every complete code, in its canonical
 * one-line form, and leaves the rest in the input. So a code moves to the
 * list the moment its last character is typed, a paste of several codes
 * lands as several entries, and a code pasted onto the end of another is
 * split back into two instead of being read as one broken line.
 */
object CodeEntry {
    /** Symbols in a card code for a 256-bit key: header, key share and checksum. */
    const val CODE_SYMBOLS = 72

    /**
     * @property accepted complete codes found, canonical and in order.
     * @property remaining what is left for the input: text that is not
     *   yet, or not, a code.
     */
    class Absorbed(val accepted: List<String>, val remaining: String)

    fun absorb(input: String): Absorbed {
        val accepted = mutableListOf<String>()
        val remaining = mutableListOf<String>()
        for (line in input.lines()) {
            if (line.isBlank()) continue
            val codes = codesIn(line)
            if (codes == null) remaining += line.trim() else accepted += codes
        }
        return Absorbed(accepted, remaining.joinToString("\n"))
    }

    /**
     * Why [text] is not a code, or null while it may still be one being
     * typed. Shortness alone is never a problem: the person is not done.
     */
    fun problem(text: String): InvalidShareCodeException.Reason? {
        val line = text.lines().firstOrNull { it.isNotBlank() } ?: return null
        val symbols = symbolsOf(line)
        return try {
            ShareCode.decode(line)
            null
        } catch (invalid: InvalidShareCodeException) {
            // A short code fails its checksum too; only a wrong character
            // is worth mentioning before the last one has been typed.
            val stillTyping = symbols.length < CODE_SYMBOLS &&
                    invalid.reason != InvalidShareCodeException.Reason.INVALID_CHARACTER
            if (stillTyping) null else invalid.reason
        }
    }

    /** Characters typed so far, not counting hyphens and spaces. */
    fun symbolCount(text: String): Int = symbolsOf(text).length

    /** The codes on one line: one code, several run together, or none. */
    private fun codesIn(line: String): List<String>? {
        decodeOrNull(line)?.let { return listOf(it) }
        val symbols = symbolsOf(line)
        if (symbols.length <= CODE_SYMBOLS || symbols.length % CODE_SYMBOLS != 0) return null
        val pieces = symbols.chunked(CODE_SYMBOLS).map { decodeOrNull(it) ?: return null }
        return pieces
    }

    private fun decodeOrNull(text: String): String? = try {
        ShareCode.encode(ShareCode.decode(text))
    } catch (invalid: InvalidShareCodeException) {
        null
    }

    private fun symbolsOf(text: String): String = text.filterNot { it == '-' || it.isWhitespace() }
}
