package org.yuani.kinring.qr

import org.yuani.kinring.encoding.Crc32
import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.sharing.KeyShare
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class QrCodeTest {
    private val sharePayload = "040G6182VTPVXVR0041061050R3GG28A1C60T3GF208H44RM2MB1E60S38DHR78Y3ZHV927Z"

    private fun rows(code: QrCode): List<String> = List(code.size) { y ->
        CharArray(code.size) { x -> if (code.isDark(x, y)) '#' else '.' }.concatToString()
    }

    /** CRC-32 of the symbol written as rows of '#' and '.', top to bottom. */
    private fun fingerprint(code: QrCode): Int = Crc32.of(rows(code).joinToString("").encodeToByteArray())

    // Reference symbols come from an unrelated implementation, the Python
    // "qrcode" library, built with the same version, level and mask.

    @Test
    fun matchesAReferenceSymbolModuleForModule() {
        val expected = listOf(
            "#######.#.#...#######",
            "#.....#.....#.#.....#",
            "#.###.#..####.#.###.#",
            "#.###.#....##.#.###.#",
            "#.###.#.##....#.###.#",
            "#.....#.#.###.#.....#",
            "#######.#.#.#.#######",
            "...........##........",
            ".#######.##.#..##...#",
            "#....#.####.##..#####",
            "....#####......#.#..#",
            "#.#.#.....#.#..#.....",
            "#.##..#..#.##.....#..",
            "........##..###..#.##",
            "#######.##....#.###.#",
            "#.....#.##...###..##.",
            "#.###.#.##.......###.",
            "#.###.#.##..#..#.##..",
            "#.###.#.####.#..##...",
            "#.....#.#.#.......#.#",
            "#######..###.#..#....",
        )
        val code = QrCode.encode("HELLO WORLD", ErrorCorrection.QUARTILE, forcedMask = 2)
        assertEquals(1, code.version)
        assertEquals(expected, rows(code))
    }

    @Test
    fun aShareCodeMatchesTheReferenceUnderEveryMask() {
        val expected = listOf(
            0x6f7fabe1, 0x593323de, 0x9b5ab964, 0x4e813593,
            0x059b93b7, 0xfb31dcf5, 0x08bc6d24, 0x9822ac3e,
        ).map { it.toInt() }
        val actual = (0 until 8).map { mask ->
            val code = QrCode.encode(sharePayload, ErrorCorrection.MEDIUM, forcedMask = mask)
            assertEquals(4, code.version)
            fingerprint(code)
        }
        assertEquals(expected, actual)
    }

    @Test
    fun byteModeAndMultiBlockSymbolsMatchTheReference() {
        // Lower-case text forces byte mode; version 3 at low correction.
        val bytes = QrCode.encode("kinring: the key that stays with the family", ErrorCorrection.LOW, 5)
        assertEquals(3, bytes.version)
        assertEquals(0xa806c49f.toInt(), fingerprint(bytes))

        // Version 10 at medium correction: five interleaved blocks of
        // unequal length, plus the version information field.
        val large = QrCode.encode("A".repeat(311), ErrorCorrection.MEDIUM, 1)
        assertEquals(10, large.version)
        assertEquals(0x2812001f, fingerprint(large))
    }

    @Test
    fun capacityMatchesThePublishedTables() {
        // Characters that fit, from the capacity tables of ISO/IEC 18004.
        val alphanumeric = mapOf(
            ErrorCorrection.LOW to (25 to 395),
            ErrorCorrection.MEDIUM to (20 to 311),
            ErrorCorrection.QUARTILE to (16 to 221),
            ErrorCorrection.HIGH to (10 to 174),
        )
        for ((level, limits) in alphanumeric) {
            val (versionOne, versionTen) = limits
            assertEquals(1, QrCode.encode("A".repeat(versionOne), level).version, "$level")
            assertEquals(2, QrCode.encode("A".repeat(versionOne + 1), level).version, "$level")
            assertEquals(10, QrCode.encode("A".repeat(versionTen), level).version, "$level")
            assertFailsWith<IllegalArgumentException>("$level") { QrCode.encode("A".repeat(versionTen + 1), level) }
        }
        assertEquals(1, QrCode.encode("a".repeat(17), ErrorCorrection.LOW).version)
        assertEquals(2, QrCode.encode("a".repeat(18), ErrorCorrection.LOW).version)
        assertEquals(10, QrCode.encode("a".repeat(271), ErrorCorrection.LOW).version)
        assertFailsWith<IllegalArgumentException> { QrCode.encode("a".repeat(272), ErrorCorrection.LOW) }
    }

    @Test
    fun sizeGrowsByFourModulesPerVersion() {
        assertEquals(21, QrCode.encode("A").size)
        assertEquals(33, QrCode.encode(sharePayload).size)
        assertEquals(57, QrCode.encode("A".repeat(311)).size)
    }

    @Test
    fun everySymbolHasItsThreeFinderPatternsAndTheDarkModule() {
        val finder = listOf("#######", "#.....#", "#.###.#", "#.###.#", "#.###.#", "#.....#", "#######")
        for (text in listOf("A", sharePayload, "A".repeat(311), "家人")) {
            val grid = rows(QrCode.encode(text))
            val size = grid.size
            for ((left, top) in listOf(0 to 0, size - 7 to 0, 0 to size - 7)) {
                val found = List(7) { grid[top + it].substring(left, left + 7) }
                assertEquals(finder, found, "$text at ($left, $top)")
            }
            assertEquals('#', grid[size - 8][8], text)
        }
    }

    @Test
    fun theChosenMaskIsStableAndInRange() {
        val first = QrCode.encode(sharePayload)
        val second = QrCode.encode(sharePayload)
        assertTrue(first.mask in 0..7)
        assertEquals(first.mask, second.mask)
        assertEquals(rows(first), rows(second))
        // Choosing a mask automatically must agree with forcing that mask.
        assertEquals(rows(first), rows(QrCode.encode(sharePayload, ErrorCorrection.MEDIUM, first.mask)))
    }

    @Test
    fun textInAnyLanguageIsAccepted() {
        val code = QrCode.encode("給家人的鑰匙 🔑")
        assertTrue(code.version in QrCode.MIN_VERSION..QrCode.MAX_VERSION)
        assertEquals(ErrorCorrection.MEDIUM, code.errorCorrection)
    }

    @Test
    fun readingOutsideTheSymbolIsRejected() {
        val code = QrCode.encode("A")
        assertFailsWith<IllegalArgumentException> { code.isDark(-1, 0) }
        assertFailsWith<IllegalArgumentException> { code.isDark(0, code.size) }
        assertFailsWith<IllegalArgumentException> { QrCode.encode("A", ErrorCorrection.LOW, forcedMask = 8) }
    }

    @Test
    fun aSharesQrCodeCarriesItsShareCode() {
        val share = KeyShare(0xDEADBEEF.toInt(), 3, 5, true, 2, ByteArray(32) { it.toByte() })
        assertEquals(sharePayload, ShareQr.payload(share))
        assertEquals(share, ShareCode.decode(ShareQr.payload(share)))

        val code = ShareQr.encode(share)
        assertEquals(4, code.version)
        assertEquals(33, code.size)
        assertEquals(ErrorCorrection.MEDIUM, code.errorCorrection)
    }

    @Test
    fun svgHasAQuietZoneAndOneShapePerDarkRun() {
        val code = QrCode.encode("HELLO WORLD", ErrorCorrection.QUARTILE, forcedMask = 2)
        val svg = QrSvg.render(code, moduleSize = 10)
        val side = (21 + 2 * QrSvg.QUIET_ZONE) * 10
        assertTrue(svg.startsWith("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 $side $side\""))
        assertTrue(svg.endsWith("</svg>"))

        val darkRuns = rows(code).sumOf { row -> Regex("#+").findAll(row).count() }
        assertEquals(darkRuns, Regex("M\\d+ \\d+h").findAll(svg).count())
        // The top-left module is dark and sits just inside the quiet zone.
        assertTrue("M40 40h70v10H40z" in svg)
        assertFailsWith<IllegalArgumentException> { QrSvg.render(code, moduleSize = 0) }
    }
}
