package org.yuani.kinring.ui

import org.yuani.kinring.encoding.InvalidShareCodeException
import org.yuani.kinring.flow.LineResult
import org.yuani.kinring.flow.LineStatus
import org.yuani.kinring.kit.DrillResult
import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitException
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.sharing.RecoveryProgress

/** Plain-language text for everything the core can report. */
internal object Messages {
    fun shareTitle(share: KeyShare): String =
        if (share.isSealed) "Sealed share" else "Share ${share.index} of ${share.shareCount}"

    fun progress(progress: RecoveryProgress?): String {
        if (progress == null) return "Enter share codes, one per line."
        val parts = mutableListOf("${progress.sharesHeld} of ${progress.sharesNeeded} shares gathered")
        if (progress.sealedShareNeeded) {
            parts += if (progress.sealedShareHeld) "sealed share present" else "sealed share still needed"
        }
        val summary = parts.joinToString(", ")
        return if (progress.isComplete) "$summary. Ready." else "$summary."
    }

    fun line(result: LineResult): String {
        val what = when (val status = result.status) {
            is LineStatus.Accepted -> "accepted"
            is LineStatus.Invalid -> invalidCode(status.reason)
            LineStatus.Duplicate -> "this share was already entered"
            LineStatus.FromAnotherKit -> "this share belongs to a different kit"
            LineStatus.Conflicting -> "another share already claims this position"
        }
        return "Line ${result.lineNumber}: $what"
    }

    private fun invalidCode(reason: InvalidShareCodeException.Reason): String = when (reason) {
        InvalidShareCodeException.Reason.EMPTY -> "empty"
        InvalidShareCodeException.Reason.INVALID_CHARACTER -> "contains a character that never appears in a code"
        InvalidShareCodeException.Reason.WRONG_LENGTH -> "too short or too long; check for missing groups"
        InvalidShareCodeException.Reason.CHECKSUM_MISMATCH -> "a character is mistyped or two are swapped"
        InvalidShareCodeException.Reason.UNSUPPORTED_VERSION -> "made by a newer version of Kinring"
        InvalidShareCodeException.Reason.MALFORMED -> "not a valid share"
    }

    fun openFailure(reason: KitException.Reason): String = when (reason) {
        KitException.Reason.NOT_A_KIT -> "This file is not a Kinring kit."
        KitException.Reason.UNSUPPORTED_VERSION -> "This kit was made by a newer version of Kinring."
        KitException.Reason.TRUNCATED -> "The kit file is incomplete."
        KitException.Reason.MIXED_SHARES -> "These shares come from different kits."
        KitException.Reason.SHARES_FROM_ANOTHER_KIT -> "These shares belong to a different kit."
        KitException.Reason.NOT_ENOUGH_SHARES -> "More shares are needed."
        KitException.Reason.WRONG_KEY -> "A share is damaged, or the kit file was changed."
        KitException.Reason.CORRUPT_CONTENT -> "The kit opened but its contents are damaged."
    }

    fun drill(result: DrillResult): String = when (result) {
        DrillResult.PASSED -> "Drill passed. These shares would open the kit."
        DrillResult.INCOMPLETE -> "Not enough shares yet."
        DrillResult.MIXED_SHARES -> "These shares come from different kits."
        DrillResult.SHARES_FROM_ANOTHER_KIT -> "These shares belong to a different kit."
        DrillResult.FAILED -> "Drill failed: a share is damaged."
    }

    fun category(category: KitCategory): String = when (category) {
        KitCategory.OTHER -> "Other"
        KitCategory.DEVICE_UNLOCK -> "Unlocking devices"
        KitCategory.EMAIL -> "Email"
        KitCategory.ACCOUNTS -> "Accounts"
        KitCategory.PHOTOS_AND_FILES -> "Photos and files"
        KitCategory.SUBSCRIPTIONS -> "Subscriptions"
        KitCategory.FINANCES -> "Finances"
        KitCategory.LETTER -> "Letter"
    }
}
