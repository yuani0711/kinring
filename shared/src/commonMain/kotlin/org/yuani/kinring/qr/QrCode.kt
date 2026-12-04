package org.yuani.kinring.qr

/**
 * A QR code symbol (ISO/IEC 18004), versions 1 to 10.
 *
 * A symbol is a square grid of dark and light modules. Coordinates start
 * at the top-left corner; [isDark] reports one module. The quiet zone, the
 * blank margin a scanner needs, is not part of the grid: renderers add it.
 *
 * Text made only of digits, upper-case letters and a few symbols is stored
 * in the compact alphanumeric mode; anything else is stored as UTF-8 bytes.
 *
 * @property version the symbol version, 1..[MAX_VERSION].
 * @property errorCorrection the level the symbol was built with.
 * @property mask the mask pattern applied, 0..7.
 */
class QrCode private constructor(
    val version: Int,
    val errorCorrection: ErrorCorrection,
    val mask: Int,
    private val modules: BooleanArray,
) {
    /** Modules per side: 21 for version 1, four more per version. */
    val size: Int = sizeOf(version)

    /** True if the module in column [x], row [y] is dark. */
    fun isDark(x: Int, y: Int): Boolean {
        require(x in 0 until size && y in 0 until size) { "Module ($x, $y) is outside the symbol." }
        return modules[y * size + x]
    }

    companion object {
        const val MIN_VERSION = 1
        const val MAX_VERSION = 10

        /**
         * Encodes [text] in the smallest version that holds it.
         *
         * @throws IllegalArgumentException if [text] does not fit in
         *   version [MAX_VERSION] at the requested [level].
         */
        fun encode(text: String, level: ErrorCorrection = ErrorCorrection.MEDIUM): QrCode =
            encode(text, level, forcedMask = null)

        /** As [encode], but with a fixed mask so tests can compare symbols. */
        internal fun encode(text: String, level: ErrorCorrection, forcedMask: Int?): QrCode {
            require(forcedMask == null || forcedMask in 0 until MASK_COUNT) { "Mask must be 0..7." }
            val segment = Segment.of(text)
            val version = (MIN_VERSION..MAX_VERSION).firstOrNull { candidate ->
                segment.bitLength(candidate) <= dataCodewords(candidate, level) * BITS_PER_BYTE
            }
            requireNotNull(version) { "Text is too long for a version $MAX_VERSION QR code." }

            val data = segment.toCodewords(version, dataCodewords(version, level))
            val codewords = addErrorCorrection(data, version, level)
            val grid = Grid(version)
            grid.drawFunctionPatterns()
            grid.drawCodewords(codewords)

            val mask = forcedMask ?: (0 until MASK_COUNT).minBy { candidate ->
                grid.applyMask(candidate)
                grid.drawFormatBits(level, candidate)
                val penalty = grid.penalty()
                grid.applyMask(candidate) // XOR again to undo
                penalty
            }
            grid.applyMask(mask)
            grid.drawFormatBits(level, mask)
            return QrCode(version, level, mask, grid.modules)
        }

        private const val BITS_PER_BYTE = 8
        private const val MASK_COUNT = 8

        internal fun sizeOf(version: Int): Int = 17 + 4 * version

        // Indexed by [level.ordinal][version - 1]; from ISO/IEC 18004, table 9.
        private val ECC_CODEWORDS_PER_BLOCK = arrayOf(
            intArrayOf(7, 10, 15, 20, 26, 18, 20, 24, 30, 18),
            intArrayOf(10, 16, 26, 18, 24, 16, 18, 22, 22, 26),
            intArrayOf(13, 22, 18, 26, 18, 24, 18, 22, 20, 24),
            intArrayOf(17, 28, 22, 16, 22, 28, 26, 26, 24, 28),
        )
        private val BLOCK_COUNT = arrayOf(
            intArrayOf(1, 1, 1, 1, 1, 2, 2, 2, 2, 4),
            intArrayOf(1, 1, 1, 2, 2, 4, 4, 4, 5, 5),
            intArrayOf(1, 1, 2, 2, 4, 4, 6, 6, 8, 8),
            intArrayOf(1, 1, 2, 4, 4, 4, 5, 6, 8, 8),
        )

        internal fun alignmentCount(version: Int): Int = if (version == 1) 0 else version / 7 + 2

        /** Modules left for data and error correction once fixed patterns are drawn. */
        private fun rawDataModules(version: Int): Int {
            var result = (16 * version + 128) * version + 64
            val alignments = alignmentCount(version)
            if (alignments > 0) result -= (25 * alignments - 10) * alignments - 55
            if (version >= VERSION_INFO_FROM) result -= 36
            return result
        }

        internal const val VERSION_INFO_FROM = 7

        private fun rawCodewords(version: Int): Int = rawDataModules(version) / BITS_PER_BYTE

        internal fun dataCodewords(version: Int, level: ErrorCorrection): Int =
            rawCodewords(version) -
                    ECC_CODEWORDS_PER_BLOCK[level.ordinal][version - 1] * BLOCK_COUNT[level.ordinal][version - 1]

        /**
         * Splits [data] into blocks, appends Reed-Solomon codewords to
         * each, and interleaves them as the standard requires.
         */
        private fun addErrorCorrection(data: ByteArray, version: Int, level: ErrorCorrection): ByteArray {
            val blockCount = BLOCK_COUNT[level.ordinal][version - 1]
            val eccLength = ECC_CODEWORDS_PER_BLOCK[level.ordinal][version - 1]
            val total = rawCodewords(version)
            val shortBlocks = blockCount - total % blockCount
            val shortDataLength = total / blockCount - eccLength
            val generator = ReedSolomon.generator(eccLength)

            val dataBlocks = ArrayList<ByteArray>(blockCount)
            val eccBlocks = ArrayList<ByteArray>(blockCount)
            var offset = 0
            for (block in 0 until blockCount) {
                val length = shortDataLength + if (block < shortBlocks) 0 else 1
                val chunk = data.copyOfRange(offset, offset + length)
                offset += length
                dataBlocks += chunk
                eccBlocks += ReedSolomon.remainder(chunk, generator)
            }

            val result = ByteArray(total)
            var position = 0
            for (i in 0..shortDataLength) {
                for (chunk in dataBlocks) if (i < chunk.size) result[position++] = chunk[i]
            }
            for (i in 0 until eccLength) {
                for (ecc in eccBlocks) result[position++] = ecc[i]
            }
            return result
        }
    }
}
