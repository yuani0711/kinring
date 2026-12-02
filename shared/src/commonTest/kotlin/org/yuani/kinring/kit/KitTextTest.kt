package org.yuani.kinring.kit

import org.yuani.kinring.kit.KitException.Reason
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KitTextTest {
    private val file = ByteArray(1089) { (it * 37 + 11).toByte() }

    @Test
    fun aKitSurvivesTheRoundTrip() {
        assertContentEquals(file, KitText.decode(KitText.encode(file)))
    }

    @Test
    fun theTextHasAHeaderShortLinesAndAnEnd() {
        val lines = KitText.encode(file).trimEnd().lines()
        assertEquals("KINRING KIT 1", lines.first())
        assertEquals("END", lines.last())
        assertTrue(lines.drop(1).dropLast(1).all { it.length in 1..64 })
    }

    @Test
    fun surroundingTextSpacingAndCaseAreTolerated() {
        val text = KitText.encode(file)
        val messy = "Here is Mei's kit:\n\n" + text.lowercase().replace("\n", "\n   ") + "\nThanks!"
        assertContentEquals(file, KitText.decode(messy))
        assertTrue(KitText.looksLikeKit(messy))
    }

    @Test
    fun textWithoutAKitIsNotAKit() {
        assertFalse(KitText.looksLikeKit("0400-6181-9VT4"))
        assertEquals(Reason.NOT_A_KIT, assertFailsWith<KitException> { KitText.decode("hello") }.reason)
    }

    @Test
    fun aChangedSymbolIsReportedAsDamage() {
        val text = KitText.encode(file)
        val position = text.indexOf('\n') + 30
        val changed = text.substring(0, position) + (if (text[position] == 'A') 'B' else 'A') + text.substring(position + 1)
        assertEquals(Reason.DAMAGED_TEXT, assertFailsWith<KitException> { KitText.decode(changed) }.reason)
    }

    @Test
    fun textLongerThanAnyKitIsRefused() {
        val tooLong = "KINRING KIT 1\n" + "0".repeat(KitVault.MAX_KIT_BYTES * 2) + "\nEND"
        assertEquals(Reason.TOO_LARGE, assertFailsWith<KitException> { KitText.decode(tooLong) }.reason)
    }

    @Test
    fun aMissingLineIsReportedAsDamage() {
        val lines = KitText.encode(file).lines().toMutableList()
        lines.removeAt(3)
        val reason = assertFailsWith<KitException> { KitText.decode(lines.joinToString("\n")) }.reason
        assertEquals(Reason.DAMAGED_TEXT, reason)
    }
}
