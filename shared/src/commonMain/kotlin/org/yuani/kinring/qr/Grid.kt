package org.yuani.kinring.qr

import kotlin.math.abs
import kotlin.math.max

/**
 * The module grid of a QR code while it is being built.
 *
 * Function modules (finder, timing and alignment patterns, format and
 * version information) are fixed by the standard. Everything else holds
 * data and is the only part a mask may change.
 */
internal class Grid(private val version: Int) {
    private val size = QrCode.sizeOf(version)
    val modules = BooleanArray(size * size)
    private val isFunction = BooleanArray(size * size)

    private fun get(x: Int, y: Int): Boolean = modules[y * size + x]

    private fun setFunction(x: Int, y: Int, dark: Boolean) {
        modules[y * size + x] = dark
        isFunction[y * size + x] = true
    }

    fun drawFunctionPatterns() {
        for (i in 0 until size) {
            setFunction(TIMING_LINE, i, i % 2 == 0)
            setFunction(i, TIMING_LINE, i % 2 == 0)
        }
        drawFinder(FINDER_CENTRE, FINDER_CENTRE)
        drawFinder(size - 1 - FINDER_CENTRE, FINDER_CENTRE)
        drawFinder(FINDER_CENTRE, size - 1 - FINDER_CENTRE)

        val positions = alignmentPositions()
        val last = positions.size - 1
        for (i in positions.indices) {
            for (j in positions.indices) {
                // The three corners with finder patterns have no alignment pattern.
                val onFinder = (i == 0 && j == 0) || (i == 0 && j == last) || (i == last && j == 0)
                if (!onFinder) drawAlignment(positions[i], positions[j])
            }
        }

        // Reserve the format and version areas; real values come later.
        drawFormatBits(ErrorCorrection.LOW, 0)
        drawVersion()
    }

    /** A finder pattern with its light separator, clipped to the grid. */
    private fun drawFinder(centreX: Int, centreY: Int) {
        for (dy in -4..4) {
            for (dx in -4..4) {
                val x = centreX + dx
                val y = centreY + dy
                if (x !in 0 until size || y !in 0 until size) continue
                val ring = max(abs(dx), abs(dy))
                setFunction(x, y, ring != 2 && ring != 4)
            }
        }
    }

    private fun drawAlignment(centreX: Int, centreY: Int) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                setFunction(centreX + dx, centreY + dy, max(abs(dx), abs(dy)) != 1)
            }
        }
    }

    private fun alignmentPositions(): IntArray {
        val count = QrCode.alignmentCount(version)
        if (count == 0) return IntArray(0)
        val step = (version * 4 + count * 2 + 1) / (count * 2 - 2) * 2
        val positions = IntArray(count)
        positions[0] = TIMING_LINE
        var position = size - 7
        for (i in count - 1 downTo 1) {
            positions[i] = position
            position -= step
        }
        return positions
    }

    /**
     * Writes the 15-bit format field, which records the error correction
     * level and the mask, protected by a BCH code. It is stored twice.
     */
    fun drawFormatBits(level: ErrorCorrection, mask: Int) {
        val data = (level.formatBits shl 3) or mask
        var remainder = data
        repeat(10) { remainder = (remainder shl 1) xor ((remainder ushr 9) * FORMAT_GENERATOR) }
        val bits = ((data shl 10) or remainder) xor FORMAT_MASK
        fun bit(i: Int) = (bits ushr i) and 1 == 1

        // First copy, around the top-left finder.
        for (i in 0..5) setFunction(8, i, bit(i))
        setFunction(8, 7, bit(6))
        setFunction(8, 8, bit(7))
        setFunction(7, 8, bit(8))
        for (i in 9 until 15) setFunction(14 - i, 8, bit(i))

        // Second copy, split between the other two finders.
        for (i in 0 until 8) setFunction(size - 1 - i, 8, bit(i))
        for (i in 8 until 15) setFunction(8, size - 15 + i, bit(i))
        setFunction(8, size - 8, true) // Always dark.
    }

    /** Writes the 18-bit version field, present from version 7. */
    private fun drawVersion() {
        if (version < QrCode.VERSION_INFO_FROM) return
        var remainder = version
        repeat(12) { remainder = (remainder shl 1) xor ((remainder ushr 11) * VERSION_GENERATOR) }
        val bits = (version shl 12) or remainder
        for (i in 0 until 18) {
            val dark = (bits ushr i) and 1 == 1
            val a = size - 11 + i % 3
            val b = i / 3
            setFunction(a, b, dark)
            setFunction(b, a, dark)
        }
    }

    /**
     * Places [codewords] in the zigzag order the standard defines: two
     * columns at a time from the right edge, alternating upwards and
     * downwards, skipping function modules.
     */
    fun drawCodewords(codewords: ByteArray) {
        var index = 0
        val totalBits = codewords.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == TIMING_LINE) right = TIMING_LINE - 1
            for (vertical in 0 until size) {
                for (j in 0..1) {
                    val x = right - j
                    val upward = (right + 1) and 2 == 0
                    val y = if (upward) size - 1 - vertical else vertical
                    if (!isFunction[y * size + x] && index < totalBits) {
                        val byte = codewords[index ushr 3].toInt()
                        modules[y * size + x] = (byte ushr (7 - (index and 7))) and 1 == 1
                        index++
                    }
                    // Any leftover modules stay light: the remainder bits.
                }
            }
            right -= 2
        }
        check(index == totalBits) { "Placed $index of $totalBits bits." }
    }

    /** Flips data modules according to [mask]. Applying it twice undoes it. */
    fun applyMask(mask: Int) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> x * y % 2 + x * y % 3 == 0
                    6 -> (x * y % 2 + x * y % 3) % 2 == 0
                    7 -> ((x + y) % 2 + x * y % 3) % 2 == 0
                    else -> error("Mask must be 0..7.")
                }
                val position = y * size + x
                if (invert && !isFunction[position]) modules[position] = !modules[position]
            }
        }
    }

    /**
     * Scores how hard the current pattern is to scan; lower is better.
     * The four rules are those of the standard: long runs, 2x2 blocks,
     * shapes that look like a finder pattern, and an uneven dark ratio.
     */
    fun penalty(): Int {
        var result = 0
        for (line in 0 until size) {
            result += runPenalty { get(it, line) } + runPenalty { get(line, it) }
            result += finderLikePenalty { get(it, line) } + finderLikePenalty { get(line, it) }
        }
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val colour = get(x, y)
                if (colour == get(x + 1, y) && colour == get(x, y + 1) && colour == get(x + 1, y + 1)) {
                    result += BLOCK_PENALTY
                }
            }
        }
        val dark = modules.count { it }
        val deviation = abs(dark * 20 - modules.size * 10) / modules.size
        return result + deviation * BALANCE_PENALTY
    }

    /** Three points for a run of five, one more for each extra module. */
    private fun runPenalty(at: (Int) -> Boolean): Int {
        var result = 0
        var runLength = 1
        for (i in 1 until size) {
            if (at(i) == at(i - 1)) {
                runLength++
                if (runLength == RUN_THRESHOLD) result += RUN_PENALTY else if (runLength > RUN_THRESHOLD) result++
            } else {
                runLength = 1
            }
        }
        return result
    }

    /** Forty points for each dark-light-dark-dark-dark-light-dark with four light beside it. */
    private fun finderLikePenalty(at: (Int) -> Boolean): Int {
        var result = 0
        for (start in 0..size - FINDER_LIKE.size) {
            if (FINDER_LIKE.indices.all { at(start + it) == FINDER_LIKE[it] } ||
                FINDER_LIKE.indices.all { at(start + it) == FINDER_LIKE[FINDER_LIKE.size - 1 - it] }
            ) {
                result += FINDER_LIKE_PENALTY
            }
        }
        return result
    }

    private companion object {
        const val TIMING_LINE = 6
        const val FINDER_CENTRE = 3
        const val FORMAT_GENERATOR = 0x537
        const val FORMAT_MASK = 0x5412
        const val VERSION_GENERATOR = 0x1F25
        const val RUN_THRESHOLD = 5
        const val RUN_PENALTY = 3
        const val BLOCK_PENALTY = 3
        const val FINDER_LIKE_PENALTY = 40
        const val BALANCE_PENALTY = 10
        val FINDER_LIKE = booleanArrayOf(true, false, true, true, true, false, true, false, false, false, false)
    }
}
