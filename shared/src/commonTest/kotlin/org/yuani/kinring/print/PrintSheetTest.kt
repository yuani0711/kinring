package org.yuani.kinring.print

import org.yuani.kinring.sharing.KeyShare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrintSheetTest {
    private val shares = (1..3).map { KeyShare(42, 2, 3, false, it, ByteArray(32) { byte -> (byte * it).toByte() }) }

    @Test
    fun everyCardAppearsOnceInOrder() {
        val html = PrintSheet.html(shares, "Mei")
        assertEquals(3, Regex("<svg ").findAll(html).count())
        val first = html.indexOf(">Card 1 of 3<")
        val second = html.indexOf(">Card 2 of 3<")
        val third = html.indexOf(">Card 3 of 3<")
        assertTrue(first in 0 until second && second < third)
    }

    @Test
    fun theSheetPrintsOneA6CardPerPage() {
        val html = PrintSheet.html(shares)
        assertTrue(html.startsWith("<!DOCTYPE html>"))
        assertTrue("@page { size: 105mm 148mm; margin: 0; }" in html)
        assertTrue("<title>Kinring cards</title>" in html)
    }

    @Test
    fun theOwnerNameIsEscapedInTheTitle() {
        val html = PrintSheet.html(shares, "<Mei>")
        assertTrue("<title>Kinring cards for &lt;Mei&gt;</title>" in html)
        assertFalse("<Mei>" in html)
    }

    @Test
    fun theSheetLoadsNothingAndRunsNothing() {
        val html = PrintSheet.html(shares)
        assertFalse("<script" in html)
        assertFalse("http://" in html.replace("http://www.w3.org/2000/svg", ""))
        assertFalse("https://" in html)
    }
}
