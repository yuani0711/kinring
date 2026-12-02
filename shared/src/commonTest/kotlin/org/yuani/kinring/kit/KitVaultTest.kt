package org.yuani.kinring.kit

import org.yuani.kinring.kit.KitException.Reason
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.testing.CountingRandom
import org.yuani.kinring.testing.FakeCipher
import org.yuani.kinring.testing.runSuspend
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class KitVaultTest {
    private val content = KitContent(
        ownerName = "An-I",
        updatedAtEpochSeconds = 1_795_000_000L,
        entries = listOf(
            KitEntry(KitCategory.DEVICE_UNLOCK, "Phone passcode", "2580"),
            KitEntry(KitCategory.LETTER, "給家人", "照片都在外接硬碟裡。", recipient = "家人"),
        ),
    )

    private fun vault(seed: Int = 7) = KitVault(FakeCipher(), CountingRandom(seed))

    private fun create(sealed: Boolean = false, seed: Int = 7): CreatedKit =
        runSuspend { vault(seed).create(content, threshold = 3, shareCount = 5, withSealedShare = sealed) }

    private fun open(kitFile: ByteArray, shares: List<KeyShare>): KitContent =
        runSuspend { vault().open(kitFile, shares) }

    private fun drill(kitFile: ByteArray, shares: List<KeyShare>): DrillResult =
        runSuspend { vault().drill(kitFile, shares) }

    private fun openReason(kitFile: ByteArray, shares: List<KeyShare>): Reason =
        assertFailsWith<KitException> { open(kitFile, shares) }.reason

    private fun damaged(share: KeyShare): KeyShare {
        val data = share.data
        data[0] = (data[0].toInt() xor 1).toByte()
        return KeyShare(share.splitId, share.threshold, share.shareCount, share.sealedRequired, share.index, data)
    }

    @Test
    fun aKitOpensWithAnyThreeOfFiveShares() {
        val kit = create()
        assertEquals(content, open(kit.kitFile, kit.shares.take(3)))
        assertEquals(content, open(kit.kitFile, listOf(kit.shares[4], kit.shares[1], kit.shares[3])))
    }

    @Test
    fun aKitWithASealedShareNeedsIt() {
        val kit = create(sealed = true)
        val family = kit.shares.filterNot { it.isSealed }
        assertEquals(Reason.NOT_ENOUGH_SHARES, openReason(kit.kitFile, family))
        assertEquals(content, open(kit.kitFile, family.take(3) + kit.shares.last()))
    }

    @Test
    fun tooFewSharesAreReportedNotGuessed() {
        val kit = create()
        assertEquals(Reason.NOT_ENOUGH_SHARES, openReason(kit.kitFile, kit.shares.take(2)))
        assertEquals(Reason.NOT_ENOUGH_SHARES, openReason(kit.kitFile, emptyList()))
    }

    @Test
    fun sharesOfAnotherKitAreRecognised() {
        val mine = create(seed = 1)
        val other = create(seed = 2)
        assertEquals(Reason.SHARES_FROM_ANOTHER_KIT, openReason(mine.kitFile, other.shares.take(3)))
        assertEquals(DrillResult.SHARES_FROM_ANOTHER_KIT, drill(mine.kitFile, other.shares.take(3)))
    }

    @Test
    fun sharesMixedFromTwoKitsAreRecognised() {
        val mine = create(seed = 1)
        val other = create(seed = 2)
        val mixed = listOf(mine.shares[0], mine.shares[1], other.shares[2])
        assertEquals(Reason.MIXED_SHARES, openReason(mine.kitFile, mixed))
        assertEquals(DrillResult.MIXED_SHARES, drill(mine.kitFile, mixed))
    }

    @Test
    fun aDamagedShareFailsAuthenticationInsteadOfReturningGarbage() {
        val kit = create()
        val shares = listOf(damaged(kit.shares[0]), kit.shares[1], kit.shares[2])
        assertEquals(Reason.WRONG_KEY, openReason(kit.kitFile, shares))
        assertEquals(DrillResult.FAILED, drill(kit.kitFile, shares))
    }

    @Test
    fun drillPassesWithEnoughGenuineShares() {
        val plain = create()
        assertEquals(DrillResult.PASSED, drill(plain.kitFile, plain.shares.takeLast(3)))
        val sealed = create(sealed = true)
        assertEquals(DrillResult.PASSED, drill(sealed.kitFile, sealed.shares.take(3) + sealed.shares.last()))
    }

    @Test
    fun drillReportsWhenMoreSharesAreNeeded() {
        val kit = create(sealed = true)
        assertEquals(DrillResult.INCOMPLETE, drill(kit.kitFile, kit.shares.take(2)))
        assertEquals(DrillResult.INCOMPLETE, drill(kit.kitFile, kit.shares.take(3)))
        assertEquals(DrillResult.INCOMPLETE, drill(kit.kitFile, emptyList()))
    }

    @Test
    fun drillNeverTouchesTheEncryptedContent() {
        val kit = create()
        // Destroy everything after the header. A drill must still pass,
        // because it only verifies the check tag in the header.
        val headerOnly = kit.kitFile.copyOf()
        for (i in KitVault.HEADER_SIZE until headerOnly.size) headerOnly[i] = 0
        assertEquals(DrillResult.PASSED, drill(headerOnly, kit.shares.take(3)))
        assertEquals(Reason.WRONG_KEY, openReason(headerOnly, kit.shares.take(3)))
    }

    @Test
    fun changingAnyByteOfTheFileIsDetected() {
        val kit = create()
        val shares = kit.shares.take(3)
        for (position in kit.kitFile.indices step 7) {
            val altered = kit.kitFile.copyOf()
            altered[position] = (altered[position].toInt() xor 0x40).toByte()
            val failure = assertFailsWith<KitException>("position $position") { open(altered, shares) }
            assertFalse(failure.reason == Reason.CORRUPT_CONTENT, "position $position")
        }
    }

    @Test
    fun unreadableFilesAreExplained() {
        val kit = create()
        val vault = vault()
        fun inspectReason(bytes: ByteArray) = assertFailsWith<KitException> { vault.inspect(bytes) }.reason

        assertEquals(Reason.NOT_A_KIT, inspectReason(ByteArray(0)))
        assertEquals(Reason.NOT_A_KIT, inspectReason("PK-not-a-kit".encodeToByteArray()))
        assertEquals(Reason.TRUNCATED, inspectReason(kit.kitFile.copyOf(4)))
        assertEquals(Reason.TRUNCATED, inspectReason(kit.kitFile.copyOf(KitVault.HEADER_SIZE)))
        val newer = kit.kitFile.copyOf().also { it[4] = 2 }
        assertEquals(Reason.UNSUPPORTED_VERSION, inspectReason(newer))
    }

    @Test
    fun inspectReadsTheHeaderWithoutAKey() {
        val kit = create()
        val header = vault().inspect(kit.kitFile)
        assertEquals(KitVault.VERSION, header.version)
        assertEquals(kit.shares.first().splitId, header.splitId)
    }

    @Test
    fun theOwnerCanUpdateTheKitAndExistingSharesStillOpenIt() {
        val kit = create()
        val changed = content.copy(entries = content.entries + KitEntry(KitCategory.EMAIL, "Main email", "new"))
        val updated = runSuspend { vault(seed = 99).update(changed, kit.ownerKey, kit.shares.first().splitId) }

        assertFalse(updated.contentEquals(kit.kitFile))
        assertEquals(changed, open(updated, kit.shares.take(3)))
        assertEquals(DrillResult.PASSED, drill(updated, kit.shares.take(3)))
    }

    @Test
    fun updatingDrawsFreshNonces() {
        val kit = create()
        val splitId = kit.shares.first().splitId
        val again = runSuspend { vault(seed = 99).update(content, kit.ownerKey, splitId) }
        // Bytes 9..33 hold the two nonces.
        assertFalse(kit.kitFile.copyOfRange(9, 33).contentEquals(again.copyOfRange(9, 33)))
    }

    @Test
    fun updateRejectsAKeyOfTheWrongSize() {
        assertFailsWith<IllegalArgumentException> {
            runSuspend { vault().update(content, ByteArray(16), 1) }
        }
    }

    @Test
    fun kitsOfDifferentSmallSizesAreTheSameLength() {
        val short = runSuspend { vault().create(KitContent("a", 0, emptyList()), 2, 2, false) }
        val longer = create()
        assertEquals(short.kitFile.size, longer.kitFile.size)
    }

    @Test
    fun paddingRoundTripsAndFillsWholeBlocks() {
        for (length in listOf(0, 1, 1019, 1020, 1021, 5000)) {
            val bytes = ByteArray(length) { it.toByte() }
            val padded = KitVault.pad(bytes)
            assertEquals(0, padded.size % KitVault.PADDING_BLOCK, "length $length")
            assertContentEquals(bytes, KitVault.unpad(padded), "length $length")
        }
        assertEquals(KitVault.PADDING_BLOCK, KitVault.pad(ByteArray(1020)).size)
        assertEquals(2 * KitVault.PADDING_BLOCK, KitVault.pad(ByteArray(1021)).size)
    }

    @Test
    fun largeContentIsPaddedToWholeMinutesOfVoice() {
        val oneMinuteOrLess = KitVault.pad(ByteArray(100_000))
        assertEquals(KitVault.VOICE_PADDING_BLOCK, oneMinuteOrLess.size)
        assertEquals(2 * KitVault.VOICE_PADDING_BLOCK, KitVault.pad(ByteArray(KitVault.VOICE_PADDING_BLOCK)).size)
        val bytes = ByteArray(700_000) { it.toByte() }
        assertContentEquals(bytes, KitVault.unpad(KitVault.pad(bytes)))
    }

    @Test
    fun anOversizedFileIsRejectedBeforeAnythingElse() {
        val huge = ByteArray(KitVault.MAX_KIT_BYTES + 1)
        assertEquals(KitException.Reason.TOO_LARGE, assertFailsWith<KitException> { vault().inspect(huge) }.reason)
    }

    @Test
    fun tooMuchContentForOneKitIsRefused() {
        val letter = KitEntry(KitCategory.LETTER, "To you", "x".repeat(KitVault.MAX_KIT_BYTES), "you")
        val failure = assertFailsWith<KitException> {
            runSuspend { vault().create(KitContent("a", 0, listOf(letter)), 2, 2, false) }
        }
        assertEquals(KitException.Reason.TOO_LARGE, failure.reason)
    }

    @Test
    fun unpadRejectsAnImpossibleLength() {
        assertNull(KitVault.unpad(ByteArray(2)))
        assertNull(KitVault.unpad(byteArrayOf(0x7F, 0, 0, 0, 1, 2, 3)))
        assertNull(KitVault.unpad(byteArrayOf(-1, -1, -1, -1, 1, 2, 3)))
    }
}
