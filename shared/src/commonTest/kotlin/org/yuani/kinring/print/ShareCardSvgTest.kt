package org.yuani.kinring.print

import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.qr.QrSvg
import org.yuani.kinring.qr.ShareQr
import org.yuani.kinring.sharing.KeyShare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShareCardSvgTest {
    private val family = KeyShare(0xDEADBEEF.toInt(), 3, 5, false, 2, ByteArray(32) { it.toByte() })
    private val sealed = KeyShare(7, 3, 5, true, KeyShare.SEALED_INDEX, ByteArray(32) { 1 })

    @Test
    fun aCardIsAnA6SvgDocument() {
        val svg = ShareCardSvg.render(family)
        assertTrue(svg.startsWith("""<svg xmlns="http://www.w3.org/2000/svg" width="105mm" height="148mm" viewBox="0 0 105 148">"""))
        assertTrue(svg.endsWith("</svg>"))
    }

    @Test
    fun aCardShowsItsTitleRequirementAndEveryCodeGroup() {
        val svg = ShareCardSvg.render(family, ownerName = "An-I")
        assertTrue(">Card 2 of 5<" in svg)
        assertTrue(">For An-I&apos;s kit<" in svg)
        assertTrue(">Any 3 of these 5 cards open the kit.<" in svg)
        val groups = ShareCode.encode(family).split('-')
        assertEquals(18, groups.size)
        for (row in groups.chunked(3)) assertTrue(">${row.joinToString("  ")}<" in svg, row.toString())
    }

    @Test
    fun theCardCarriesTheSameQrCodeAsTheShare() {
        val svg = ShareCardSvg.render(family)
        assertTrue("""<path d="${QrSvg.modulePath(ShareQr.encode(family))}" fill="#000000"/>""" in svg)
    }

    @Test
    fun sealedAndFamilyCardsAreWordedDifferently() {
        val svg = ShareCardSvg.render(sealed)
        assertTrue(">Sealed card<" in svg)
        assertTrue(">Opens the kit with any 3 of the 5 family cards.<" in svg)
        assertTrue("fill=\"#3F5E50\"" in svg)

        val needsSeal = KeyShare(7, 3, 5, true, 1, ByteArray(32))
        assertTrue(">Any 3 cards and the sealed card open the kit.<" in ShareCardSvg.render(needsSeal))
    }

    @Test
    fun noOwnerNameMeansNoOwnerLine() {
        assertFalse("kit</text>" in ShareCardSvg.render(family, ownerName = "  ").substringBefore("<g transform"))
    }

    @Test
    fun ownerNamesAreEscaped() {
        val svg = ShareCardSvg.render(family, ownerName = "<Tom & \"Jerry\">")
        assertTrue(">For &lt;Tom &amp; &quot;Jerry&quot;&gt;&apos;s kit<" in svg)
        assertFalse("<Tom" in svg)
    }

    @Test
    fun numbersAreFormattedTheSameOnEveryPlatform() {
        assertEquals("0", ShareCardSvg.n(0.0))
        assertEquals("105", ShareCardSvg.n(105.0))
        assertEquals("1.5", ShareCardSvg.n(1.5))
        assertEquals("1.12", ShareCardSvg.n(1.1234))
        assertEquals("1.1234", ShareCardSvg.n(1.1234, 4))
        assertEquals("-3.6", ShareCardSvg.n(-3.6))
        assertEquals("0", ShareCardSvg.n(-0.001))
        assertEquals("2", ShareCardSvg.n(1.999))
    }
}
