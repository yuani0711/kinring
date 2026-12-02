package org.yuani.kinring.flow

import org.yuani.kinring.encoding.InvalidShareCodeException.Reason
import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.sharing.KeyShare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CodeEntryTest {
    private fun code(index: Int): String =
        ShareCode.encode(KeyShare(77, 3, 5, false, index, ByteArray(32) { (it * index + 3).toByte() }))

    private val one = code(1)
    private val two = code(2)

    @Test
    fun aCompleteCodeLeavesTheInput() {
        val absorbed = CodeEntry.absorb(one)
        assertEquals(listOf(one), absorbed.accepted)
        assertEquals("", absorbed.remaining)
    }

    @Test
    fun codesAreAlwaysEnteredInTheirCanonicalForm() {
        val sloppy = one.replace("-", " ").lowercase()
        assertEquals(listOf(one), CodeEntry.absorb(sloppy).accepted)
        assertEquals(CodeEntry.CODE_SYMBOLS, CodeEntry.symbolCount(one))
    }

    @Test
    fun aPartlyTypedCodeStaysWithoutComplaint() {
        val partial = one.take(30)
        val absorbed = CodeEntry.absorb(partial)
        assertEquals(emptyList(), absorbed.accepted)
        assertEquals(partial, absorbed.remaining)
        assertNull(CodeEntry.problem(partial))
    }

    @Test
    fun aPasteOfSeveralCodesBecomesSeveralEntries() {
        assertEquals(listOf(one, two), CodeEntry.absorb("$one\n\n$two\n").accepted)
    }

    @Test
    fun aCodePastedOntoTheEndOfAnotherIsSplitBack() {
        val absorbed = CodeEntry.absorb(one + two)
        assertEquals(listOf(one, two), absorbed.accepted)
        assertEquals("", absorbed.remaining)
    }

    @Test
    fun textThatIsNotACodeStaysForTheInput() {
        val absorbed = CodeEntry.absorb("$one\nhello")
        assertEquals(listOf(one), absorbed.accepted)
        assertEquals("hello", absorbed.remaining)
    }

    @Test
    fun aFullLengthMistakeIsReported() {
        val position = 20
        val wrong = one.substring(0, position) + (if (one[position] == 'A') 'B' else 'A') + one.substring(position + 1)
        assertEquals(Reason.CHECKSUM_MISMATCH, CodeEntry.problem(wrong))
        assertEquals(Reason.INVALID_CHARACTER, CodeEntry.problem("040G-61!"))
    }
}
