package org.yuani.kinring.sharing

import org.yuani.kinring.testing.CountingRandom
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeySplitterTest {

    private val key = ByteArray(32) { (it * 7 + 3).toByte() }

    private fun split(sealed: Boolean, seed: Int = 7): List<KeyShare> =
        KeySplitter.split(key, threshold = 3, shareCount = 5, withSealedShare = sealed, CountingRandom(seed))

    @Test
    fun plainSplitRecoversFromAnyThreeFamilyShares() {
        val shares = split(sealed = false)
        assertEquals(5, shares.size)
        assertTrue(shares.none { it.isSealed })
        assertContentEquals(key, KeySplitter.recover(shares.take(3)))
        assertContentEquals(key, KeySplitter.recover(listOf(shares[4], shares[1], shares[3])))
    }

    @Test
    fun sealedSplitReturnsFamilySharesThenTheSealedShare() {
        val shares = split(sealed = true)
        assertEquals(6, shares.size)
        assertEquals(listOf(1, 2, 3, 4, 5, KeyShare.SEALED_INDEX), shares.map { it.index })
        assertTrue(shares.last().isSealed)
        assertTrue(shares.all { it.sealedRequired && it.size == key.size })
    }

    @Test
    fun sealedSplitRecoversWithThreeFamilySharesAndTheSealedShare() {
        val shares = split(sealed = true)
        val gathered = listOf(shares[0], shares[2], shares[4], shares.last())
        assertContentEquals(key, KeySplitter.recover(gathered))
    }

    @Test
    fun sealedSplitCannotBeRecoveredByTheFamilyAlone() {
        val family = split(sealed = true).filterNot { it.isSealed }
        val progress = KeySplitter.progress(family)
        assertEquals(0, progress.sharesMissing)
        assertTrue(progress.sealedShareMissing)
        assertFalse(progress.isComplete)
        assertFailsWith<IllegalArgumentException> { KeySplitter.recover(family) }
    }

    @Test
    fun familySharesOfASealedSplitDoNotCombineToTheKey() {
        // What the family could compute without the sealed share is the
        // masked secret, which must differ from the key.
        val family = split(sealed = true).filterNot { it.isSealed }
        val masked = Shamir.combine(family.take(3).map { Share(it.index, it.data) })
        assertFalse(key.contentEquals(masked))
    }

    @Test
    fun sealedShareAloneIsNotEnough() {
        val sealed = split(sealed = true).last()
        val progress = KeySplitter.progress(listOf(sealed))
        assertEquals(3, progress.sharesMissing)
        assertTrue(progress.sealedShareHeld)
        assertFailsWith<IllegalArgumentException> { KeySplitter.recover(listOf(sealed)) }
    }

    @Test
    fun progressCountsDistinctSharesAndIgnoresRepeats() {
        val shares = split(sealed = false)
        val progress = KeySplitter.progress(listOf(shares[0], shares[0], shares[1]))
        assertEquals(2, progress.sharesHeld)
        assertEquals(3, progress.sharesNeeded)
        assertEquals(1, progress.sharesMissing)
        assertFalse(progress.isComplete)
    }

    @Test
    fun recoverToleratesRepeatedCopiesOfAShare() {
        val shares = split(sealed = false)
        val gathered = listOf(shares[0], shares[1], shares[0], shares[2])
        assertContentEquals(key, KeySplitter.recover(gathered))
    }

    @Test
    fun sharesFromDifferentSplitsAreRejected() {
        val first = split(sealed = false, seed = 1)
        val second = split(sealed = false, seed = 2)
        val mixed = listOf(first[0], first[1], second[2])
        assertFailsWith<MismatchedSharesException> { KeySplitter.progress(mixed) }
        assertFailsWith<MismatchedSharesException> { KeySplitter.recover(mixed) }
    }

    @Test
    fun conflictingCopiesOfOneShareAreRejected() {
        val shares = split(sealed = false)
        val original = shares[0]
        val tampered = KeyShare(
            original.splitId, original.threshold, original.shareCount,
            original.sealedRequired, original.index, ByteArray(original.size),
        )
        assertFailsWith<MismatchedSharesException> {
            KeySplitter.progress(listOf(original, tampered))
        }
    }

    @Test
    fun emptyInputsAreRejected() {
        assertFailsWith<IllegalArgumentException> { KeySplitter.progress(emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            KeySplitter.split(ByteArray(0), 2, 3, false, CountingRandom())
        }
    }

    @Test
    fun keyShareRejectsInconsistentFields() {
        val data = ByteArray(4)
        assertFailsWith<IllegalArgumentException> { KeyShare(1, 1, 3, false, 1, data) }
        assertFailsWith<IllegalArgumentException> { KeyShare(1, 3, 2, false, 1, data) }
        assertFailsWith<IllegalArgumentException> { KeyShare(1, 2, 3, false, 4, data) }
        assertFailsWith<IllegalArgumentException> { KeyShare(1, 2, 3, false, KeyShare.SEALED_INDEX, data) }
        assertFailsWith<IllegalArgumentException> { KeyShare(1, 2, 3, false, 1, ByteArray(0)) }
    }

    @Test
    fun keyShareDoesNotPrintItsData() {
        val shares = split(sealed = true)
        assertEquals("KeyShare(2 of 5, threshold=3, sealedRequired=true)", shares[1].toString())
        assertEquals("KeyShare(sealed, threshold=3, sealedRequired=true)", shares.last().toString())
    }
}
