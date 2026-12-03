package org.yuani.kinring.print

import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitEntry
import org.yuani.kinring.voice.VoiceNote
import org.yuani.kinring.voice.Wav
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeepsakeTest {
    private val voice = VoiceNote.of(ShortArray(1600) { (it % 200 - 100).toShort() })
    private val letter = KitEntry(KitCategory.LETTER, "Letter", "Thank you <for> everything.", recipient = "Mum")
    private val phone = KitEntry(KitCategory.DEVICE_UNLOCK, "Phone", "2580")

    @Test
    fun itHoldsTheLettersAndTheVoiceButNotThePasswords() {
        val content = KitContent("Mei", 1_795_000_000L, listOf(phone, letter), voice)
        val html = Keepsake.html(content, "Opened with cards 1, 3 and 5.")
        assertTrue("From Mei" in html)
        assertTrue("To Mum," in html)
        assertTrue("Thank you &lt;for&gt; everything." in html)
        assertTrue("\u2014 Mei" in html)
        assertTrue("Written on 18 November 2026." in html)
        assertTrue("Opened with cards 1, 3 and 5." in html)
        assertFalse("2580" in html)
        assertFalse("<script" in html)
    }

    @Test
    fun theVoiceIsAnOrdinaryWavInsideThePage() {
        val html = Keepsake.html(KitContent("Mei", 0, emptyList(), voice))
        val wav = Wav.encode(voice.samples(), voice.sampleRate)
        assertTrue("data:audio/wav;base64,${Base64Text.encode(wav)}\"" in html)
        assertTrue("In Mei&apos;s own voice" in html)
    }

    @Test
    fun onlyKitsWithALetterOrAVoiceHaveAKeepsake() {
        assertFalse(Keepsake.hasAny(KitContent("Mei", 0, listOf(phone))))
        assertTrue(Keepsake.hasAny(KitContent("Mei", 0, listOf(phone, letter))))
        assertTrue(Keepsake.hasAny(KitContent("Mei", 0, emptyList(), voice)))
    }

    @Test
    fun base64MatchesTheStandard() {
        // RFC 4648, section 10.
        val cases = listOf("" to "", "f" to "Zg==", "fo" to "Zm8=", "foo" to "Zm9v", "foob" to "Zm9vYg==",
            "fooba" to "Zm9vYmE=", "foobar" to "Zm9vYmFy")
        for ((plain, encoded) in cases) assertEquals(encoded, Base64Text.encode(plain.encodeToByteArray()))
        assertEquals("/+8=", Base64Text.encode(byteArrayOf(-1, -17)))
    }
}
