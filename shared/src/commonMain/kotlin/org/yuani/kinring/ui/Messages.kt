package org.yuani.kinring.ui

import org.yuani.kinring.encoding.InvalidShareCodeException
import org.yuani.kinring.flow.LineResult
import org.yuani.kinring.flow.LineStatus
import org.yuani.kinring.kit.DrillResult
import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitException
import org.yuani.kinring.kit.displayName
import org.yuani.kinring.sharing.KeyShare

/** Plain-language text for everything the core can report. */
internal object Messages {
    const val NO_MICROPHONE = "No microphone could be opened. Check that one is connected and that Kinring may use it."

    fun shareTitle(share: KeyShare): String =
        if (share.isSealed) "Sealed card" else "Card ${share.index} of ${share.shareCount}"

    fun shareRequirement(share: KeyShare): String = when {
        share.isSealed -> "Opens the kit with any ${share.threshold} of the ${share.shareCount} family cards"
        share.sealedRequired -> "Any ${share.threshold} cards and the sealed card open the kit"
        else -> "Any ${share.threshold} of these cards open the kit"
    }

    fun ring(state: RingState?): String {
        if (state == null) return "No cards entered yet."
        val cards = state.held.filter { it != KeyShare.SEALED_INDEX }.sorted()
        val parts = mutableListOf(
            "${state.familyHeld} of ${state.needed} cards needed" +
                if (cards.isEmpty()) "" else " (cards ${cards.joinToString(", ")})",
        )
        if (state.sealedRequired) {
            parts += if (KeyShare.SEALED_INDEX in state.held) "sealed card present" else "sealed card still needed"
        }
        val summary = parts.joinToString(", ")
        return if (state.complete) "$summary. Ready to open." else "$summary."
    }

    /** The rule chosen in step 2, in one sentence. */
    fun plan(threshold: Int, cardCount: Int, sealed: Boolean): String =
        if (sealed) {
            "Any $threshold of the $cardCount people, together with the sealed card, can open the kit."
        } else {
            "Any $threshold of the $cardCount people can open the kit together. Fewer than $threshold see nothing."
        }

    /** What else to know about the cards, for the preview beside step 2. */
    fun planDetails(sealed: Boolean): List<String> = buildList {
        add("Give one card each to people you trust: a partner, children, a sibling, a close friend.")
        add("Each card alone reveals nothing, so losing one is not a leak, and the others still work.")
        if (sealed) add("The sealed card stays with a bank or a lawyer until it is needed.")
        add("Once a year, practise with the cards. Nothing inside is shown.")
    }

    /**
     * Which cards opened a kit, by number, for the line under its title and
     * for saved copies: the family learns which cards still work. It is a
     * note, not a record anyone can rely on: the app is offline and the kit
     * has many copies.
     */
    fun openedWith(shares: List<KeyShare>): String {
        val numbers = shares.filter { !it.isSealed }.map { it.index }.sorted()
        val family = when (numbers.size) {
            0 -> ""
            1 -> "card ${numbers[0]}"
            else -> "cards " + numbers.dropLast(1).joinToString(", ") + " and " + numbers.last()
        }
        val sealed = shares.any { it.isSealed }
        return when {
            family.isEmpty() -> if (sealed) "Opened with the sealed card." else ""
            sealed -> "Opened with $family, and the sealed card."
            else -> "Opened with $family."
        }
    }

    /** What is wrong with an entered card, or null if nothing is. */
    fun entryProblem(status: LineStatus): String? = when (status) {
        is LineStatus.Accepted -> null
        is LineStatus.Invalid -> "Not a valid card code."
        LineStatus.Duplicate -> "This card was already added."
        LineStatus.FromAnotherKit -> "This card belongs to a different kit."
        LineStatus.Conflicting -> "Another code was added for the same card. One of them is wrong."
    }

    /** What is wrong with the code being typed. */
    fun codeProblem(reason: InvalidShareCodeException.Reason): String =
        invalidCode(reason).replaceFirstChar { it.uppercase() } + "."

    fun line(result: LineResult): String {
        val what = when (val status = result.status) {
            is LineStatus.Accepted -> "accepted"
            is LineStatus.Invalid -> invalidCode(status.reason)
            LineStatus.Duplicate -> "this card was already entered"
            LineStatus.FromAnotherKit -> "this card belongs to a different kit"
            LineStatus.Conflicting -> "another code was entered for the same card"
        }
        return "Line ${result.lineNumber}: $what"
    }

    private fun invalidCode(reason: InvalidShareCodeException.Reason): String = when (reason) {
        InvalidShareCodeException.Reason.EMPTY -> "empty"
        InvalidShareCodeException.Reason.INVALID_CHARACTER -> "contains a character that never appears in a code"
        InvalidShareCodeException.Reason.WRONG_LENGTH -> "too short or too long; check for missing groups"
        InvalidShareCodeException.Reason.CHECKSUM_MISMATCH -> "a character is mistyped or two are swapped"
        InvalidShareCodeException.Reason.UNSUPPORTED_VERSION -> "made by a newer version of Kinring"
        InvalidShareCodeException.Reason.MALFORMED -> "not a valid card code"
    }

    fun openFailure(reason: KitException.Reason): String = when (reason) {
        KitException.Reason.NOT_A_KIT -> "This file is not a Kinring kit."
        KitException.Reason.UNSUPPORTED_VERSION -> "This kit was made by a newer version of Kinring."
        KitException.Reason.TRUNCATED -> "The kit file is incomplete."
        KitException.Reason.MIXED_SHARES -> "These cards come from different kits."
        KitException.Reason.SHARES_FROM_ANOTHER_KIT -> "These cards belong to a different kit."
        KitException.Reason.NOT_ENOUGH_SHARES -> "More cards are needed."
        KitException.Reason.WRONG_KEY -> "One of the cards is damaged, or the kit file was changed."
        KitException.Reason.CORRUPT_CONTENT -> "The kit opened but its contents are damaged."
        KitException.Reason.DAMAGED_TEXT -> "Part of the kit text is missing or changed. Copy all of it again."
        KitException.Reason.TOO_LARGE -> "This is too large to be a Kinring kit."
    }

    fun practice(result: DrillResult): String = when (result) {
        DrillResult.PASSED -> "These cards work. Together they would open the kit."
        DrillResult.INCOMPLETE -> "Not enough cards yet."
        DrillResult.MIXED_SHARES -> "These cards come from different kits."
        DrillResult.SHARES_FROM_ANOTHER_KIT -> "These cards belong to a different kit."
        DrillResult.FAILED -> "These cards would not open the kit. One of them is damaged."
    }

    fun category(category: KitCategory): String = category.displayName
}
