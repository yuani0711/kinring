package org.yuani.kinring.print

import org.yuani.kinring.sharing.KeyShare

/**
 * All of a kit's cards in one HTML page, one A6 card per printed page.
 *
 * HTML rather than PDF because every platform already has a browser that
 * prints it correctly, and building a PDF would mean a library. The page
 * holds no script and loads nothing, so it works offline.
 */
object PrintSheet {
    fun html(shares: List<KeyShare>, ownerName: String = ""): String = buildString {
        val owner = ownerName.trim()
        val title = if (owner.isEmpty()) "Kinring cards" else "Kinring cards for ${ShareCardSvg.escape(owner)}"
        append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n")
        append("<title>").append(title).append("</title>\n")
        append("<style>\n")
        append("@page { size: 105mm 148mm; margin: 0; }\n")
        append("body { margin: 0; background: #F3F5F2; font-family: Helvetica, Arial, sans-serif; }\n")
        append(".card { break-after: page; display: flex; justify-content: center; padding: 8mm 0; }\n")
        append(".card:last-child { break-after: auto; }\n")
        append(".card svg { box-shadow: 0 1mm 4mm rgba(30, 43, 40, 0.18); }\n")
        append("p { text-align: center; color: #4A5A55; }\n")
        append("@media print { body { background: none; } .card { padding: 0; } ")
        append(".card svg { box-shadow: none; } p { display: none; } }\n")
        append("</style>\n</head>\n<body>\n")
        append("<p>Print this page. Each card prints on its own A6 page; ")
        append("on A4 paper, choose four pages per sheet.</p>\n")
        for (share in shares) {
            append("<div class=\"card\">").append(ShareCardSvg.render(share, owner)).append("</div>\n")
        }
        append("</body>\n</html>\n")
    }
}
