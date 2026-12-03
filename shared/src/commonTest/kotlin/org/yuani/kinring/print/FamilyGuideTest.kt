package org.yuani.kinring.print

import org.yuani.kinring.sharing.KeyShare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FamilyGuideTest {
    private fun shares(sealed: Boolean) = (1..5).map { KeyShare(9, 3, 5, sealed, it, ByteArray(32)) }

    @Test
    fun theGuideStatesWhatIsNeeded() {
        val html = FamilyGuide.html(shares(sealed = false), "Mei", "Mei's kit.kinring")
        assertTrue("How to open the kit left by Mei" in html)
        assertTrue("Mei&apos;s kit.kinring" in html)
        assertTrue("Any 3 of the 5 cards" in html)
        assertFalse("sealed card" in html)
    }

    @Test
    fun thereIsALineToFillInForEachCardHolder() {
        val html = FamilyGuide.html(shares(sealed = false))
        assertEquals(10, Regex("class=\"line\"").findAll(html).count())
    }

    @Test
    fun aSealedKitSaysWhereTheSealedCardIs() {
        val html = FamilyGuide.html(shares(sealed = true), "Mei")
        assertTrue("The sealed card" in html)
        assertTrue("Where the sealed card is kept" in html)
        assertEquals(12, Regex("class=\"line\"").findAll(html).count())
    }

    @Test
    fun namesAreEscapedAndNothingIsLoaded() {
        val html = FamilyGuide.html(shares(sealed = false), "<Mei>")
        assertFalse("<Mei>" in html)
        assertTrue("&lt;Mei&gt;" in html)
        assertFalse("<script" in html)
        assertFalse("src=" in html)
    }

    @Test
    fun theAppIsLinkedAndItsAddressShownInFull() {
        val html = FamilyGuide.html(shares(sealed = false))
        val url = FamilyGuide.PROJECT_URL
        assertTrue("<a href=\"$url\">$url</a>" in html)
    }
}
