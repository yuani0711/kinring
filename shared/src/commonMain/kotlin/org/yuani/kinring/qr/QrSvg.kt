package org.yuani.kinring.qr

/** Renders a [QrCode] as a standalone SVG image, for printed share cards. */
object QrSvg {
    /** The margin of light modules a scanner needs around the symbol. */
    const val QUIET_ZONE = 4

    /**
     * @param moduleSize the side of one module, in SVG user units.
     * @return SVG markup with a white background and black modules.
     */
    fun render(code: QrCode, moduleSize: Int = 8): String {
        require(moduleSize > 0) { "Module size must be positive." }
        val side = (code.size + 2 * QUIET_ZONE) * moduleSize
        return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $side $side" """ +
            """width="$side" height="$side" shape-rendering="crispEdges">""" +
            """<rect width="$side" height="$side" fill="#fff"/>""" +
            """<path d="${modulePath(code, moduleSize)}" fill="#000"/></svg>"""
    }

    /**
     * The dark modules as SVG path data, in whole units of [moduleSize],
     * offset by the quiet zone. Each horizontal run of dark modules is one
     * rectangle, which keeps the path short.
     */
    internal fun modulePath(code: QrCode, moduleSize: Int = 1): String {
        val path = StringBuilder()
        for (y in 0 until code.size) {
            var x = 0
            while (x < code.size) {
                if (!code.isDark(x, y)) {
                    x++
                    continue
                }
                val start = x
                while (x < code.size && code.isDark(x, y)) x++
                val left = (start + QUIET_ZONE) * moduleSize
                val top = (y + QUIET_ZONE) * moduleSize
                path.append("M$left ${top}h${(x - start) * moduleSize}v${moduleSize}H${left}z")
            }
        }
        return path.toString()
    }
}
