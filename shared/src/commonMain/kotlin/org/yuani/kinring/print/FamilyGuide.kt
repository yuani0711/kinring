package org.yuani.kinring.print

import org.yuani.kinring.sharing.KeyShare

/**
 * A one-page guide for the family, printed or kept beside the kit file.
 *
 * A kit can sit untouched for twenty years, and the people who open it
 * may never have heard of Kinring. The guide tells them, in plain words,
 * what the kit is, what they need, and what to do, with blank lines the
 * owner fills in by hand: who holds a card, and where the sealed card is.
 * Nothing in it is secret, so it can be kept with the kit and copied as
 * freely.
 *
 * Plain HTML for A4 paper with no script and nothing loaded, like the
 * print sheet.
 */
object FamilyGuide {
    const val PROJECT_URL = "https://gitlab.com/yuani/kinring"

    fun html(shares: List<KeyShare>, ownerName: String = "", kitFileName: String = ""): String = buildString {
        val first = shares.firstOrNull()
        val needed = first?.threshold ?: 0
        val cards = first?.shareCount ?: 0
        val sealed = first?.sealedRequired == true
        val owner = ShareCardSvg.escape(ownerName.trim().ifEmpty { "someone who loves you" })
        val file = ShareCardSvg.escape(kitFileName.ifEmpty { "a file ending in .kinring" })

        append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n")
        append("<title>How to open the kit left by ").append(owner).append("</title>\n")
        append("<style>\n")
        append("@page { size: A4; margin: 18mm; }\n")
        append("body { font-family: Helvetica, Arial, sans-serif; color: #1E2B28; font-size: 12pt; line-height: 1.55; ")
        append("max-width: 170mm; margin: 0 auto; }\n")
        append("h1 { font-size: 20pt; margin: 0 0 4mm; }\n")
        append("h2 { font-size: 13pt; margin: 7mm 0 2mm; color: #3F5E50; }\n")
        append("ol, ul { padding-left: 6mm; margin: 0; }\n")
        append("li { margin: 1.5mm 0; }\n")
        append(".note { color: #4A5A55; }\n")
        append(".line { border-bottom: 1px solid #4A5A55; height: 8mm; margin: 1mm 0; }\n")
        append(".rule { border-top: 2px solid #B0832F; margin: 4mm 0 6mm; }\n")
        append("</style>\n</head>\n<body>\n")

        append("<h1>How to open the kit left by ").append(owner).append("</h1>\n")
        append("<div class=\"rule\"></div>\n")
        append("<p>").append(owner.replaceFirstChar { it.uppercase() })
        append(" wrote down what the family would need, such as how to unlock a phone and sign in to email, ")
        append("and perhaps a letter or a recorded message. It is locked in a Kinring kit. ")
        append("No single person can open it; the people below can, together.</p>\n")

        append("<h2>What you need</h2>\n<ul>\n")
        append("<li><strong>The kit:</strong> ").append(file).append(". ")
        append("It may also have been sent as text beginning with KINRING KIT 1.</li>\n")
        append("<li><strong>Any ").append(needed).append(" of the ").append(cards).append(" cards</strong> ")
        append("held by the people listed below.</li>\n")
        if (sealed) append("<li><strong>The sealed card</strong>, kept where it says below.</li>\n")
        append("<li><strong>The Kinring app</strong>, free at ").append(PROJECT_URL).append(".</li>\n</ul>\n")

        append("<h2>What to do</h2>\n<ol>\n")
        append("<li>Install Kinring and choose <strong>Open</strong>.</li>\n")
        append("<li>Open the kit file, or paste the kit text.</li>\n")
        append("<li>Add the code from each card, in any order. The ring fills as the cards come together.</li>\n")
        append("<li>Press <strong>Open the kit</strong>. Start with the phone, then the email: ")
        append("most other accounts can be reached from those two.</li>\n")
        append("<li>When you are done, close the kit. Anyone who can see the screen can read it.</li>\n</ol>\n")

        append("<h2>Who holds a card</h2>\n")
        append("<p class=\"note\">Filled in by hand. Each person keeps one card.</p>\n")
        repeat(cards) { append("<div class=\"line\"></div>\n") }
        if (sealed) {
            append("<h2>Where the sealed card is kept</h2>\n")
            append("<p class=\"note\">For example a bank deposit box or a lawyer, to be released on proof of death.</p>\n")
            append("<div class=\"line\"></div>\n")
        }

        append("<h2>Until then</h2>\n<ul>\n")
        append("<li>This guide and the kit are not secret: keep them together, and keep copies. ")
        append("Losing every copy of the kit is the one mistake that cannot be undone.</li>\n")
        append("<li>Keep the cards apart from each other. Never photograph a card or store all of them in one place.</li>\n")
        append("<li>Once a year, use <strong>Practice</strong> to check the cards still work. Nothing inside is shown.</li>\n")
        append("</ul>\n</body>\n</html>\n")
    }
}
