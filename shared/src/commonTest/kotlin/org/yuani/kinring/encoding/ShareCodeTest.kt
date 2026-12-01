package org.yuani.kinring.encoding

import org.yuani.kinring.encoding.InvalidShareCodeException.Reason
import org.yuani.kinring.sharing.KeyShare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ShareCodeTest {
    // Known-answer vectors produced by an independent reference
    // implementation (Python's zlib.crc32 and bit-string Base32).
    private val familyShare = KeyShare(
        splitId = 0xDEADBEEF.toInt(),
        threshold = 3,
        shareCount = 5,
        sealedRequired = true,
        index = 2,
        data = ByteArray(32) { it.toByte() },
    )
    private val familyCode =
        "040G-6182-VTPV-XVR0-0410-6105-0R3G-G28A-1C60-T3GF-208H-44RM-2MB1-E60S-38DH-R78Y-3ZHV-927Z"

    private val tinyShare = KeyShare(1, 2, 3, false, 1, byteArrayOf(0xFF.toByte()))
    private val tinyCode = "0400-40R1-0000-00FZ-G301-7G8"

    private fun reasonFor(text: String): Reason =
        assertFailsWith<InvalidShareCodeException> { ShareCode.decode(text) }.reason

    @Test
    fun encodeMatchesKnownAnswerVectors() {
        assertEquals(familyCode, ShareCode.encode(familyShare))
        assertEquals(tinyCode, ShareCode.encode(tinyShare))
    }

    @Test
    fun decodeMatchesKnownAnswerVectors() {
        assertEquals(familyShare, ShareCode.decode(familyCode))
        assertEquals(tinyShare, ShareCode.decode(tinyCode))
    }

    @Test
    fun aKeyShareOfA256BitKeyIsEighteenGroupsOfFour() {
        val groups = familyCode.split('-')
        assertEquals(18, groups.size)
        assertEquals(setOf(4), groups.map { it.length }.toSet())
    }

    @Test
    fun sealedShareRoundTrips() {
        val sealed = KeyShare(42, 2, 3, true, KeyShare.SEALED_INDEX, ByteArray(32) { 0x5A })
        assertEquals(sealed, ShareCode.decode(ShareCode.encode(sealed)))
    }

    @Test
    fun decodeIgnoresSeparatorsSpacingAndCase() {
        val sloppy = "  " + familyCode.lowercase().replace("-", " \n") + "\t"
        assertEquals(familyShare, ShareCode.decode(sloppy))
        assertEquals(familyShare, ShareCode.decode(familyCode.replace("-", "")))
    }

    @Test
    fun decodeReadsLookAlikeLettersAsDigits() {
        // The code starts "040G": O for 0 must be accepted.
        assertEquals(familyShare, ShareCode.decode("O4OG" + familyCode.drop(4)))
    }

    @Test
    fun everySingleSymbolTypoIsCaught() {
        val symbols = familyCode.replace("-", "")
        for (position in symbols.indices) {
            val replacement = if (symbols[position] == 'A') 'B' else 'A'
            val typo = symbols.replaceRange(position, position + 1, replacement.toString())
            val reason = reasonFor(typo)
            assertEquals(
                true,
                reason == Reason.CHECKSUM_MISMATCH || reason == Reason.WRONG_LENGTH,
                "position $position gave $reason",
            )
        }
    }

    @Test
    fun everySwapOfNeighbouringSymbolsIsCaught() {
        val symbols = familyCode.replace("-", "")
        for (position in 0 until symbols.length - 1) {
            if (symbols[position] == symbols[position + 1]) continue
            val swapped = StringBuilder(symbols).apply {
                this[position] = symbols[position + 1]
                this[position + 1] = symbols[position]
            }.toString()
            val reason = reasonFor(swapped)
            assertEquals(
                true,
                reason == Reason.CHECKSUM_MISMATCH || reason == Reason.WRONG_LENGTH,
                "position $position gave $reason",
            )
        }
    }

    @Test
    fun decodeExplainsWhyTextWasRejected() {
        assertEquals(Reason.EMPTY, reasonFor(""))
        assertEquals(Reason.EMPTY, reasonFor(" - - "))
        assertEquals(Reason.INVALID_CHARACTER, reasonFor(familyCode.replaceFirst('G', 'U')))
        assertEquals(Reason.INVALID_CHARACTER, reasonFor("$familyCode!"))
        assertEquals(Reason.WRONG_LENGTH, reasonFor(familyCode.dropLast(1)))
        assertEquals(Reason.WRONG_LENGTH, reasonFor("0400"))
        // Dropping two whole groups removes exactly five bytes, so the text
        // is still well-formed and only the checksum can catch it.
        assertEquals(Reason.CHECKSUM_MISMATCH, reasonFor(familyCode.dropLast(10)))
    }

    @Test
    fun aNewerFormatVersionIsReportedAsUnsupported() {
        assertEquals(Reason.UNSUPPORTED_VERSION, reasonFor(recode(tinyCode) { it[0] = 2 }))
    }

    @Test
    fun aValidChecksumOverNonsenseFieldsIsReportedAsMalformed() {
        // Threshold of 1 is never issued.
        assertEquals(Reason.MALFORMED, reasonFor(recode(tinyCode) { it[2] = 1 }))
        // Unknown flag bit.
        assertEquals(Reason.MALFORMED, reasonFor(recode(tinyCode) { it[1] = 0x02 }))
        // Index beyond the number of shares.
        assertEquals(Reason.MALFORMED, reasonFor(recode(tinyCode) { it[4] = 9 }))
    }

    /** Decodes [code], applies [change] to the raw bytes and re-signs them. */
    private fun recode(code: String, change: (ByteArray) -> Unit): String {
        val body = CrockfordBase32.decodeOrNull(code.replace("-", ""))!!
        change(body)
        val offset = body.size - 4
        val crc = Crc32.of(body, offset)
        for (i in 0 until 4) body[offset + i] = (crc ushr (8 * (3 - i))).toByte()
        return CrockfordBase32.encode(body)
    }
}
