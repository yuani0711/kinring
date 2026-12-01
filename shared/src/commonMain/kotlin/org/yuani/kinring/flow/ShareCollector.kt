package org.yuani.kinring.flow

import org.yuani.kinring.encoding.InvalidShareCodeException
import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.sharing.KeySplitter
import org.yuani.kinring.sharing.RecoveryProgress

/**
 * Reads share codes that people type or paste, one per line, and reports
 * how far they are from opening a kit.
 *
 * It holds no state: the screen keeps the text and calls [collect]
 * whenever it changes. That keeps the logic testable without any UI.
 */
object ShareCollector {
    /** Reads every non-blank line of [text] as a share code. */
    fun collect(text: String): Gathered {
        val accepted = mutableListOf<KeyShare>()
        val lines = mutableListOf<LineResult>()

        text.lines().forEachIndexed { index, raw ->
            if (raw.isBlank()) return@forEachIndexed
            val lineNumber = index + 1
            val share = try {
                ShareCode.decode(raw)
            } catch (invalid: InvalidShareCodeException) {
                lines += LineResult(lineNumber, LineStatus.Invalid(invalid.reason))
                return@forEachIndexed
            }

            val first = accepted.firstOrNull()
            val sameIndex = accepted.firstOrNull { it.index == share.index }
            val status = when {
                first != null && !share.belongsWith(first) -> LineStatus.FromAnotherKit
                sameIndex == share -> LineStatus.Duplicate
                sameIndex != null -> LineStatus.Conflicting
                else -> LineStatus.Accepted(share).also { accepted += share }
            }
            lines += LineResult(lineNumber, status)
        }

        val progress = if (accepted.isEmpty()) null else KeySplitter.progress(accepted)
        return Gathered(accepted.toList(), lines.toList(), progress)
    }
}

/**
 * The outcome of [ShareCollector.collect].
 *
 * @property shares the distinct, mutually consistent shares found.
 * @property lines what happened to each non-blank line, in order.
 * @property progress how close [shares] are to opening the kit; null when
 *   no valid share has been entered yet.
 */
class Gathered(
    val shares: List<KeyShare>,
    val lines: List<LineResult>,
    val progress: RecoveryProgress?,
) {
    /** True when enough shares are present to attempt opening. */
    val isComplete: Boolean get() = progress?.isComplete == true

    /** Lines that were not accepted, for showing hints. */
    val problems: List<LineResult> get() = lines.filter { it.status !is LineStatus.Accepted }
}

/** What happened to one line, counted from 1. */
data class LineResult(val lineNumber: Int, val status: LineStatus)

sealed interface LineStatus {
    /** A new share that fits with the others. */
    data class Accepted(val share: KeyShare) : LineStatus

    /** The text is not a valid share code. */
    data class Invalid(val reason: InvalidShareCodeException.Reason) : LineStatus

    /** The same share was already entered on an earlier line. */
    data object Duplicate : LineStatus

    /** A valid share, but from a different kit than the first one entered. */
    data object FromAnotherKit : LineStatus

    /** Claims the same position as an earlier share but has different contents. */
    data object Conflicting : LineStatus
}
