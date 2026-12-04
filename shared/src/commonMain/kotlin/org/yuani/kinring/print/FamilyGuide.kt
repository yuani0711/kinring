package org.yuani.kinring.print

import org.yuani.kinring.kit.KitTextExport
import org.yuani.kinring.sharing.KeyShare

/**
 * A guide for the family, printed or kept beside the kit file.
 *
 * A kit can sit untouched for twenty years, and the people who open it
 * may never have heard of Kinring. They will read this on a hard day. So
 * its care is in what it thinks of ahead (there is no hurry, a lost card
 * does not matter, nothing breaks by trying, keep the phone number), not
 * in words of sympathy: software should not pretend to grieve, or speak
 * for the owner. The owner's own words are inside the kit; the page leaves
 * a line for them to sign by hand.
 *
 * Two A4 pages: how to open the kit on the first, and on the second what
 * the owner fills in by hand (who holds a card, where the sealed card is)
 * and how to keep everything until it is needed. Nothing in it is secret.
 * Plain HTML with no script and nothing loaded, like the print sheet.
 */
object FamilyGuide {
    const val PROJECT_URL = "https://gitlab.com/yuani/kinring"

    /**
     * @param letter whether the kit holds a letter.
     * @param voice whether the kit holds a voice message.
     * @param practical whether the kit holds practical entries, such as
     *   how to unlock the phone.
     * @param madeOnEpochSeconds when the kit was made, printed so the
     *   family can tell which kit is newest; 0 to leave it out.
     */
    fun html(
        shares: List<KeyShare>,
        ownerName: String = "",
        kitFileName: String = "",
        letter: Boolean = false,
        voice: Boolean = false,
        practical: Boolean = true,
        madeOnEpochSeconds: Long = 0,
    ): String = buildString {
        val first = shares.firstOrNull()
        val needed = first?.threshold ?: 0
        val cards = first?.shareCount ?: 0
        val sealed = first?.sealedRequired == true
        val name = ShareCardSvg.escape(ownerName.trim())
        val named = name.isNotEmpty()
        val file = ShareCardSvg.escape(kitFileName.ifEmpty { "a file ending in .kinring" })

        // Without a name, the same sentences in neutral words.
        val title = if (named) "$name left this for you" else "This was left for you"
        val writer = if (named) name else "The person who made this kit"
        val trusted = if (named) "the people $name trusted" else "the people they trusted"
        val chose = if (named) "$name chose" else "They chose"
        val ownVoice = if (named) "$name&apos;s own voice" else "their own voice"

        append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n")
        append("<title>").append(title).append("</title>\n<style>\n")
        append("@page { size: A4; margin: 14mm 18mm; }\n")
        append("body { font-family: Helvetica, Arial, sans-serif; color: #1E2B28; font-size: 11pt; line-height: 1.42; ")
        append("max-width: 170mm; margin: 0 auto; }\n")
        append(".serif { font-family: Georgia, 'Times New Roman', serif; }\n")
        append("h1 { font-family: Georgia, 'Times New Roman', serif; font-weight: normal; font-size: 24pt; ")
        append("line-height: 1.15; margin: 0; }\n")
        append(".sub { font-family: Georgia, 'Times New Roman', serif; font-style: italic; font-size: 13pt; ")
        append("color: #4A5A55; margin: 1mm 0 0; }\n")
        append(".rule { border-top: 2px solid #B0832F; margin: 4.5mm 0; }\n")
        append(".lead { font-size: 11.5pt; }\n")
        append(".quiet { font-family: Georgia, 'Times New Roman', serif; font-style: italic; font-size: 12.5pt; }\n")
        append("h2 { font-size: 12.5pt; margin: 5mm 0 1.5mm; color: #3F5E50; break-after: avoid; }\n")
        append("p { margin: 0 0 2.5mm; }\n")
        append("ul { padding-left: 5mm; margin: 0; }\n")
        append("li { margin: 1mm 0; }\n")
        append("a { color: #3F5E50; }\n")
        // The step rail from the app: numbered dots joined by a line.
        append(".steps { list-style: none; padding: 0; margin: 0 0 3mm; counter-reset: step; }\n")
        append(".steps li { position: relative; padding: 0 0 2.5mm 11mm; margin: 0; min-height: 7mm; }\n")
        append(".steps li::before { content: counter(step); counter-increment: step; position: absolute; ")
        append("left: 0; top: -0.5mm; width: 7mm; height: 7mm; border-radius: 50%; background: #3F5E50; ")
        append("color: #fff; font-size: 10pt; font-weight: bold; text-align: center; line-height: 7mm; ")
        // Browsers drop backgrounds when printing unless asked to keep them.
        append("-webkit-print-color-adjust: exact; print-color-adjust: exact; }\n")
        append(".steps li::after { content: \"\"; position: absolute; left: 3.25mm; top: 7mm; bottom: 0; ")
        append("border-left: 1.5px solid #D5DBD5; }\n")
        append(".steps li:last-child::after { display: none; }\n")
        append(".page { break-before: page; }\n")
        append(".row { display: flex; gap: 8mm; }\n")
        append(".row > * { flex: 1; }\n")
        append(".label { font-size: 9pt; color: #4A5A55; margin-top: 2mm; }\n")
        append(".line { border-bottom: 1px solid #4A5A55; height: 8mm; }\n")
        append(".closing { margin-top: 12mm; }\n")
        append(".sign { display: flex; align-items: flex-end; gap: 8mm; margin-top: 8mm; }\n")
        append(".sign .line { flex: 1; }\n")
        append(".made { font-size: 9pt; color: #4A5A55; }\n")
        append("</style>\n</head>\n<body>\n")

        // First page: what this is, and how to open it.
        append("<h1>").append(title).append("</h1>\n")
        append("<p class=\"sub\">for when you need it</p>\n")
        append("<div class=\"rule\"></div>\n")

        append("<p class=\"lead\">").append(writer).append(" wrote down the things you would need")
        if (practical) append(", such as how to unlock the phone and sign in to email,")
        append(" so that you would not have to guess.")
        when {
            letter && voice -> append(" There is also a letter, and a message in ").append(ownVoice).append(".")
            letter -> append(" There is also a letter.")
            voice -> append(" There is also a message in ").append(ownVoice).append(".")
        }
        append("</p>\n")
        append("<p class=\"lead\">No one can open it alone. It opens when ").append(trusted)
            .append(" come together.</p>\n")
        append("<p class=\"quiet\">There is no hurry.</p>\n")

        append("<h2>What you need</h2>\n<ul>\n")
        append("<li><strong>The kit.</strong> A file named ").append(file).append(". ")
        append("It may also have come as text that begins with KINRING KIT 1.</li>\n")
        append("<li><strong>Any ").append(needed).append(" of the ").append(cards).append(" cards,</strong> ")
        append("kept by the people listed on the next page. If a card has been lost, that is all right: ")
        append("any ").append(needed).append(" will do.</li>\n")
        if (sealed) {
            append("<li><strong>The sealed card.</strong> ").append(chose)
            append(" to add it, so that no one could open the kit early, not even all the card holders together. ")
            append("Without it, the kit stays closed. It is kept outside the family, at the place written on the next page.</li>\n")
        }
        // Shown in full as well as linked: on paper only the words remain.
        append("<li><strong>The Kinring app.</strong> It is free, at <a href=\"").append(PROJECT_URL).append("\">")
        append(PROJECT_URL).append("</a>, where you will also find how to install it.</li>\n</ul>\n")

        append("<h2>How to open it</h2>\n<ol class=\"steps\">\n")
        append("<li>Install Kinring and choose <strong>Open</strong>.</li>\n")
        append("<li>Open the kit file, or paste the kit text.</li>\n")
        append("<li>Enter the code from each card, in any order. The ring fills as the cards come together.</li>\n")
        append("<li>Press <strong>Open the kit</strong>.</li>\n</ol>\n")
        append("<p>If the app says a code has a mistake, check it one character at a time. ")
        append("Nothing can be broken by trying. If you would like help, ask someone you trust, and open it together.</p>\n")

        append("<h2>Once it is open</h2>\n")
        if (practical) {
            append("<p>Start with the phone, then the email: most other accounts can be reached from those two. ")
            append("Keep the phone and its number for now, because many accounts send their sign-in codes to it.</p>\n")
        }
        if (voice) {
            append("<p>The message in ").append(ownVoice.replace(" own", ""))
            append(" can wait until you are ready. You can listen to it as many times as you like.</p>\n")
        }
        if (letter || voice) {
            append("<p>").append(if (letter && voice) "The letter and the recording" else if (letter) "The letter" else "The recording")
            append(" can be saved as a page that opens in any web browser, to keep for good.</p>\n")
        }
        append("<p>When you have finished, press <strong>Close the kit</strong>, because anyone who can see the screen ")
        append("can read it. Keep the kit and the cards until everything is done: you can open it again whenever you need to.</p>\n")

        // Second page: filled in by hand, and kept until it is needed.
        append("<div class=\"page\">\n")
        append("<h2>").append(if (named) "The people $name trusted" else "Who holds a card").append("</h2>\n")
        append("<p>Each of them keeps one card.</p>\n")
        append("<div class=\"row label\"><span>Name</span><span>How to reach them</span></div>\n")
        repeat(cards) { append("<div class=\"row\"><div class=\"line\"></div><div class=\"line\"></div></div>\n") }

        if (sealed) {
            append("<h2>Where the sealed card is kept</h2>\n")
            append("<p>A bank or a lawyer may not hear the news on their own, so please let them know. ")
            append("They will usually ask for a death certificate and your own ID.</p>\n")
            append("<div class=\"row label\"><span>Kept by</span><span>Phone or address</span></div>\n")
            append("<div class=\"row\"><div class=\"line\"></div><div class=\"line\"></div></div>\n")
        }

        append("<h2>Until it is needed</h2>\n<ul>\n")
        append("<li>This page and the kit are not secret. Keep them together, and keep copies: ")
        append("losing every copy of the kit is the one thing that cannot be put right.</li>\n")
        append("<li>Keep the cards apart. Do not photograph them, and do not keep them all in one place.</li>\n")
        append("<li>Once a year, use <strong>Practice</strong> to check the cards still work. ")
        append("It does not show what is inside.</li>\n")
        append("<li>Kinring is not a will. Anything about money or property belongs in one.</li>\n</ul>\n")

        append("<div class=\"closing\">\n")
        append("<p class=\"quiet\">Everything inside was written for you.</p>\n")
        // An unlabelled line, for the owner to sign by hand.
        append("<div class=\"sign\"><div class=\"line\"></div>")
        if (madeOnEpochSeconds > 0) {
            append("<span class=\"made\">Kit made on ").append(KitTextExport.longDate(madeOnEpochSeconds))
                .append("</span>")
        }
        append("</div>\n</div>\n</div>\n</body>\n</html>\n")
    }
}
