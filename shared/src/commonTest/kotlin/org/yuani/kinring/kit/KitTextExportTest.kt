package org.yuani.kinring.kit

import kotlin.test.Test
import kotlin.test.assertEquals

class KitTextExportTest {
    @Test
    fun practicalEntriesComeFirstAndLettersLast() {
        val content = KitContent(
            ownerName = "An-I",
            updatedAtEpochSeconds = 1_795_000_000L,
            entries = listOf(
                KitEntry(KitCategory.LETTER, "To my family", "Thank you.", recipient = "My family"),
                KitEntry(KitCategory.DEVICE_UNLOCK, "Phone", "2580"),
                KitEntry(KitCategory.EMAIL, "Main email", "an-i@example.com"),
            ),
        )
        val expected = """
            What An-I left for you
            Updated 2026-11-18

            Unlocking devices: Phone
            2580

            Email: Main email
            an-i@example.com

            To My family
            Thank you.

        """.trimIndent()
        assertEquals(expected, KitTextExport.format(content))
    }

    @Test
    fun aMissingNameDateOrRecipientIsLeftOut() {
        val content = KitContent("  ", 0, listOf(KitEntry(KitCategory.LETTER, "Note", "Be kind.")))
        assertEquals("What was left for you\n\nBe kind.\n", KitTextExport.format(content))
    }

    @Test
    fun datesMatchAReferenceCalendar() {
        // Expected values from Python's datetime, in UTC.
        val cases = mapOf(
            0L to "1970-01-01",
            86_399L to "1970-01-01",
            86_400L to "1970-01-02",
            951_782_400L to "2000-02-29",
            1_795_000_000L to "2026-11-18",
            4_102_444_800L to "2100-01-01",
            -1L to "1969-12-31",
        )
        for ((seconds, date) in cases) assertEquals(date, KitTextExport.isoDate(seconds), "$seconds")
    }
}
