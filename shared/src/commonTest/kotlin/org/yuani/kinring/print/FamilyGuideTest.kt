package org.yuani.kinring.print

import org.yuani.kinring.sharing.KeyShare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FamilyGuideTest {
    private fun shares(sealed: Boolean) = (1..5).map { KeyShare(9, 3, 5, sealed, it, ByteArray(32)) }

    private fun lines(html: String) = Regex("class=\"line\"").findAll(html).count()

    @Test
    fun theGuideStatesWhatIsNeeded() {
        val html = FamilyGuide.html(shares(sealed = false), "Mei", "Mei's kit.kinring")
        assertTrue("Mei left this for you" in html)
        assertTrue("Mei&apos;s kit.kinring" in html)
        assertTrue("Any 3 of the 5 cards" in html)
        assertTrue("any 3 will do" in html)
        assertFalse("sealed card" in html)
    }

    @Test
    fun eachCardHolderHasANameAndAWayToReachThem() {
        // Two lines a card holder, and one to sign.
        assertEquals(11, lines(FamilyGuide.html(shares(sealed = false))))
    }

    @Test
    fun aSealedKitSaysWhyTheSealedCardIsNeededAndWhereItIs() {
        val html = FamilyGuide.html(shares(sealed = true), "Mei")
        assertTrue("Mei chose to add it" in html)
        assertTrue("Where the sealed card is kept" in html)
        assertTrue("death certificate" in html)
        assertEquals(13, lines(html))
    }

    @Test
    fun withoutANameTheSentencesStayNeutral() {
        val html = FamilyGuide.html(shares(sealed = true), voice = true)
        assertTrue("This was left for you" in html)
        assertTrue("The person who made this kit wrote down" in html)
        assertTrue("the people they trusted" in html)
        assertTrue("They chose to add it" in html)
        assertTrue("a message in their own voice" in html)
        assertTrue("Who holds a card" in html)
    }

    @Test
    fun itSaysWhatTheKitHolds() {
        val both = FamilyGuide.html(shares(sealed = false), "Mei", letter = true, voice = true)
        assertTrue("There is also a letter, and a message in Mei&apos;s own voice." in both)
        assertTrue("The message in Mei&apos;s voice can wait until you are ready." in both)
        assertTrue("The letter and the recording can be saved" in both)

        val letterOnly = FamilyGuide.html(shares(sealed = false), "Mei", letter = true)
        assertTrue("There is also a letter." in letterOnly)
        assertFalse("voice" in letterOnly)

        val neither = FamilyGuide.html(shares(sealed = false), "Mei", practical = false)
        assertFalse("There is also" in neither)
        assertFalse("unlock the phone" in neither)
        assertFalse("Start with the phone" in neither)
    }

    @Test
    fun theDateTheKitWasMadeIsPrinted() {
        val html = FamilyGuide.html(shares(sealed = false), madeOnEpochSeconds = 1_795_000_000L)
        assertTrue("Kit made on 18 November 2026" in html)
        assertFalse("Kit made on" in FamilyGuide.html(shares(sealed = false)))
    }

    @Test
    fun itSaysKinringIsNotAWill() {
        assertTrue("Kinring is not a will." in FamilyGuide.html(shares(sealed = false)))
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
