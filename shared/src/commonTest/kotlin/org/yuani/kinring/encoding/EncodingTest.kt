package org.yuani.kinring.encoding

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EncodingTest {
    @Test
    fun crc32MatchesTheStandardCheckValue() {
        assertEquals(0xCBF43926.toInt(), Crc32.of("123456789".encodeToByteArray()))
    }

    @Test
    fun crc32OfNothingIsZero() {
        assertEquals(0, Crc32.of(ByteArray(0)))
    }

    @Test
    fun crc32HonoursTheLengthArgument() {
        val padded = "123456789xxxx".encodeToByteArray()
        assertEquals(0xCBF43926.toInt(), Crc32.of(padded, length = 9))
    }

    @Test
    fun base32EncodesKnownValues() {
        assertEquals("", CrockfordBase32.encode(ByteArray(0)))
        assertEquals("ZW", CrockfordBase32.encode(byteArrayOf(0xFF.toByte())))
        assertEquals("DDMPWWK9DSKG", CrockfordBase32.encode("kinring".encodeToByteArray()))
    }

    @Test
    fun base32RoundTripsEveryLengthUpToForty() {
        for (length in 0..40) {
            val bytes = ByteArray(length) { (it * 31 + length).toByte() }
            val decoded = CrockfordBase32.decodeOrNull(CrockfordBase32.encode(bytes))
            assertContentEquals(bytes, decoded, "length $length")
        }
    }

    @Test
    fun base32ReadsLowerCaseAndLookAlikeLetters() {
        val expected = CrockfordBase32.decodeOrNull("D1JP2WKMD1NPAY8")
        assertContentEquals(expected, CrockfordBase32.decodeOrNull("d1jp2wkmd1npay8"))
        assertContentEquals(expected, CrockfordBase32.decodeOrNull("DIJP2WKMDLNPAY8"))
        assertContentEquals(byteArrayOf(0), CrockfordBase32.decodeOrNull("OO"))
    }

    @Test
    fun base32RejectsSymbolsOutsideTheAlphabet() {
        assertFalse(CrockfordBase32.isSymbol('U'))
        assertFalse(CrockfordBase32.isSymbol('-'))
        assertTrue(CrockfordBase32.isSymbol('z'))
        assertNull(CrockfordBase32.decodeOrNull("ZU"))
    }

    @Test
    fun base32RejectsImpossibleLengthsAndNonZeroPadding() {
        // One symbol carries five bits: not enough for a byte.
        assertNull(CrockfordBase32.decodeOrNull("Z"))
        // Two symbols carry one byte plus two padding bits, which must be zero.
        assertNull(CrockfordBase32.decodeOrNull("ZZ"))
        // Three symbols would leave seven dangling bits.
        assertNull(CrockfordBase32.decodeOrNull("ZW0"))
    }
}
