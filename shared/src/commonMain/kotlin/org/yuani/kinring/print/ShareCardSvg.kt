package org.yuani.kinring.print

import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.qr.QrCode
import org.yuani.kinring.qr.QrSvg
import org.yuani.kinring.qr.ShareQr
import org.yuani.kinring.sharing.KeyShare
import kotlin.math.roundToLong

/**
 * A printable share card, A6 portrait (105 × 148 mm), as SVG.
 *
 * The card carries everything a holder needs without the app: who it is
 * for, how many cards open the kit, the QR code and the code itself in
 * rows of three groups. All coordinates are in millimetres.
 */
object ShareCardSvg {
    private const val WIDTH = 105.0
    private const val HEIGHT = 148.0
    private const val EDGE = 5.0
    private const val CONTENT_CENTRE = (EDGE + WIDTH) / 2
    private const val LEFT = 13.0
    private const val QR_SIDE = 46.0
    private const val QR_TOP = 42.0
    private const val CODE_TOP = 97.0
    private const val CODE_LINE = 6.2
    private const val GROUPS_PER_ROW = 3

    private const val INK = "#1E2B28"
    private const val INK_SOFT = "#4A5A55"
    private const val BRASS = "#B0832F"
    private const val WAX = "#A0582F"
    private const val TEXT_FONT = "'Atkinson Hyperlegible', Helvetica, Arial, sans-serif"
    private const val CODE_FONT = "ui-monospace, Menlo, Consolas, 'DejaVu Sans Mono', monospace"

    /**
     * @param ownerName the kit owner's name, printed so a holder knows
     *   whose kit the card opens. Leave empty to omit it.
     */
    fun render(share: KeyShare, ownerName: String = ""): String {
        val code = ShareCode.encode(share)
        val qr = ShareQr.encode(share)
        val svg = StringBuilder()
        svg.append(
            """<svg xmlns="http://www.w3.org/2000/svg" width="105mm" height="148mm" """ +
                    """viewBox="0 0 ${n(WIDTH)} ${n(HEIGHT)}">""",
        )
        svg.append("""<rect width="${n(WIDTH)}" height="${n(HEIGHT)}" fill="#FFFFFF"/>""")
        svg.append("""<rect width="${n(EDGE)}" height="${n(HEIGHT)}" fill="${if (share.isSealed) WAX else BRASS}"/>""")
        appendMark(svg, x = LEFT + 3.5, y = 13.5)
        appendText(svg, "Kinring", LEFT + 9.5, 15.3, size = 4.6, weight = 600)

        appendText(svg, title(share), LEFT, 29.0, size = 8.0, weight = 600)
        val owner = ownerName.trim()
        if (owner.isNotEmpty()) {
            appendText(svg, "For $owner's kit", LEFT, 35.8, size = 4.2, fill = INK_SOFT)
        }

        appendQr(svg, qr)
        val rows = code.split('-').chunked(GROUPS_PER_ROW)
        rows.forEachIndexed { index, row ->
            appendText(
                svg,
                row.joinToString("  "),
                CONTENT_CENTRE,
                CODE_TOP + index * CODE_LINE,
                size = 5.0,
                font = CODE_FONT,
                anchor = "middle",
                space = true,
            )
        }

        val noteTop = CODE_TOP + rows.size * CODE_LINE + 4.0
        appendText(svg, requirement(share), LEFT, noteTop, size = 3.7)
        appendText(
            svg,
            "Keep this card safe. Never post a photo of it.",
            LEFT,
            noteTop + 5.0,
            size = 3.7,
            fill = INK_SOFT
        )
        svg.append("</svg>")
        return svg.toString()
    }

    internal fun title(share: KeyShare): String =
        if (share.isSealed) "Sealed card" else "Card ${share.index} of ${share.shareCount}"

    internal fun requirement(share: KeyShare): String = when {
        share.isSealed -> "Opens the kit with any ${share.threshold} of the ${share.shareCount} family cards."
        share.sealedRequired -> "Any ${share.threshold} cards and the sealed card open the kit."
        else -> "Any ${share.threshold} of these ${share.shareCount} cards open the kit."
    }

    /** The QR code, drawn in whole module units and scaled to size. */
    private fun appendQr(svg: StringBuilder, qr: QrCode) {
        val modules = qr.size + 2 * QrSvg.QUIET_ZONE
        val scale = QR_SIDE / modules
        val left = CONTENT_CENTRE - QR_SIDE / 2
        svg.append(
            """<g transform="translate(${n(left)} ${n(QR_TOP)}) scale(${n(scale, 4)})" shape-rendering="crispEdges">""",
        )
        svg.append("""<rect width="$modules" height="$modules" fill="#FFFFFF"/>""")
        svg.append("""<path d="${QrSvg.modulePath(qr)}" fill="#000000"/></g>""")
    }

    /** A small ring with three keys: the app's mark. */
    private fun appendMark(svg: StringBuilder, x: Double, y: Double) {
        val ring = 3.6
        svg.append("""<circle cx="${n(x)}" cy="${n(y)}" r="${n(ring)}" fill="none" stroke="$BRASS" stroke-width="0.9"/>""")
        for (degrees in listOf(-90.0, 30.0, 150.0)) {
            val radians = degrees * kotlin.math.PI / 180
            val cx = x + ring * kotlin.math.cos(radians)
            val cy = y + ring * kotlin.math.sin(radians)
            svg.append("""<circle cx="${n(cx)}" cy="${n(cy)}" r="1.5" fill="$BRASS"/>""")
            svg.append("""<circle cx="${n(cx)}" cy="${n(cy)}" r="0.5" fill="#FFFFFF"/>""")
        }
    }

    private fun appendText(
        svg: StringBuilder,
        text: String,
        x: Double,
        y: Double,
        size: Double,
        weight: Int = 400,
        fill: String = INK,
        font: String = TEXT_FONT,
        anchor: String = "start",
        space: Boolean = false,
    ) {
        svg.append("""<text x="${n(x)}" y="${n(y)}" font-family="$font" font-size="${n(size)}" """)
        svg.append("""font-weight="$weight" fill="$fill" text-anchor="$anchor"""")
        if (space) svg.append(""" xml:space="preserve"""")
        svg.append(">").append(escape(text)).append("</text>")
    }

    /** Escapes text for use inside an SVG element. */
    internal fun escape(text: String): String = buildString {
        for (char in text) {
            when (char) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(char)
            }
        }
    }

    /**
     * Formats a number with at most [decimals] places and no trailing
     * zeros. Written by hand because the standard conversion of a Double
     * to text differs between the JVM and JavaScript.
     */
    internal fun n(value: Double, decimals: Int = 2): String {
        var factor = 1L
        repeat(decimals) { factor *= 10 }
        val scaled = (value * factor).roundToLong()
        val negative = scaled < 0
        val magnitude = if (negative) -scaled else scaled
        val whole = magnitude / factor
        val fraction = (magnitude % factor).toString().padStart(decimals, '0').trimEnd('0')
        val sign = if (negative && magnitude != 0L) "-" else ""
        return if (fraction.isEmpty()) "$sign$whole" else "$sign$whole.$fraction"
    }
}
