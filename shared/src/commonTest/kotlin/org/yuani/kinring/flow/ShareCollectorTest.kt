package org.yuani.kinring.flow

import org.yuani.kinring.encoding.InvalidShareCodeException.Reason
import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.sharing.KeySplitter
import org.yuani.kinring.testing.CountingRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShareCollectorTest {
    private val key = ByteArray(32) { it.toByte() }

    private fun codes(sealed: Boolean = false, seed: Int = 7): List<String> =
        KeySplitter.split(key, threshold = 3, shareCount = 5, withSealedShare = sealed, CountingRandom(seed))
            .map(ShareCode::encode)

    @Test
    fun emptyTextHasNoProgress() {
        val gathered = ShareCollector.collect("  \n\n ")
        assertTrue(gathered.shares.isEmpty())
        assertTrue(gathered.lines.isEmpty())
        assertNull(gathered.progress)
        assertFalse(gathered.isComplete)
    }

    @Test
    fun threeCodesCompleteAThreeOfFiveKit() {
        val all = codes()
        val two = ShareCollector.collect(all.take(2).joinToString("\n"))
        assertEquals(1, two.progress?.sharesMissing)
        assertFalse(two.isComplete)

        val three = ShareCollector.collect(all.take(3).joinToString("\n"))
        assertEquals(3, three.shares.size)
        assertTrue(three.isComplete)
        assertTrue(three.problems.isEmpty())
    }

    @Test
    fun aSealedKitStaysIncompleteUntilTheSealedShareArrives() {
        val all = codes(sealed = true)
        val family = ShareCollector.collect(all.take(5).joinToString("\n"))
        assertEquals(true, family.progress?.sealedShareMissing)
        assertFalse(family.isComplete)

        val withSealed = ShareCollector.collect((all.take(3) + all.last()).joinToString("\n"))
        assertTrue(withSealed.isComplete)
    }

    @Test
    fun blankLinesAndSloppyTypingAreTolerated() {
        val all = codes()
        val text = "\n" + all[0].lowercase() + "\n\n  " + all[1].replace("-", " ") + "  \n" + all[2]
        val gathered = ShareCollector.collect(text)
        assertTrue(gathered.isComplete)
        assertEquals(listOf(2, 4, 5), gathered.lines.map { it.lineNumber })
    }

    @Test
    fun anInvalidLineIsReportedWithItsNumberAndReason() {
        val all = codes()
        val gathered = ShareCollector.collect(listOf(all[0], all[1].dropLast(10), "hello!").joinToString("\n"))
        assertEquals(1, gathered.shares.size)
        assertEquals(
            listOf(
                LineResult(2, LineStatus.Invalid(Reason.CHECKSUM_MISMATCH)),
                LineResult(3, LineStatus.Invalid(Reason.INVALID_CHARACTER)),
            ),
            gathered.problems,
        )
    }

    @Test
    fun aRepeatedCodeCountsOnce() {
        val all = codes()
        val gathered = ShareCollector.collect(listOf(all[0], all[1], all[0]).joinToString("\n"))
        assertEquals(2, gathered.shares.size)
        assertEquals(listOf(LineResult(3, LineStatus.Duplicate)), gathered.problems)
    }

    @Test
    fun aCodeFromAnotherKitIsSetAside() {
        val mine = codes(seed = 1)
        val other = codes(seed = 2)
        val gathered = ShareCollector.collect(listOf(mine[0], other[1], mine[2]).joinToString("\n"))
        assertEquals(2, gathered.shares.size)
        assertEquals(listOf(LineResult(2, LineStatus.FromAnotherKit)), gathered.problems)
    }

    @Test
    fun twoDifferentSharesInTheSamePositionConflict() {
        val all = codes()
        val original = ShareCode.decode(all[0])
        val altered = KeyShare(
            original.splitId, original.threshold, original.shareCount,
            original.sealedRequired, original.index, ByteArray(original.size),
        )
        val gathered = ShareCollector.collect(listOf(all[0], ShareCode.encode(altered)).joinToString("\n"))
        assertEquals(1, gathered.shares.size)
        assertEquals(listOf(LineResult(2, LineStatus.Conflicting)), gathered.problems)
    }
}
