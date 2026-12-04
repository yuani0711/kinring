package org.yuani.kinring.print

import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitTextExport
import org.yuani.kinring.voice.Wav

/**
 * The letters and the voice from an opened kit, as one page to keep.
 *
 * Passwords are for dealing with accounts and soon change; the letter and
 * the voice are meant to be kept for good, long after Kinring may have
 * stopped running. So they are saved apart from the practical entries, in
 * the plainest forms there are: an HTML page any browser opens and prints,
 * with the recording inside it as an ordinary WAV file. Nothing is loaded
 * from anywhere and there is no script.
 *
 * A WAV of ten minutes is about 19 MB, a third more inside the page.
 */
object Keepsake {
    /** Whether [content] has anything a keepsake would hold. */
    fun hasAny(content: KitContent): Boolean =
        content.voice != null || content.entries.any { it.category == KitCategory.LETTER }

    /**
     * @param openedWith which cards opened the kit, as the app says it.
     */
    fun html(content: KitContent, openedWith: String = ""): String = buildString {
        val name = content.ownerName.trim()
        val owner = ShareCardSvg.escape(name.ifEmpty { "Someone who loves you" })
        val title = if (name.isEmpty()) "Left for you" else "From $owner"
        val letters = content.entries.filter { it.category == KitCategory.LETTER }

        append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n")
        append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
        append("<title>").append(title).append("</title>\n<style>\n")
        append("@page { size: A4; margin: 20mm; }\n")
        append("body { margin: 0 auto; max-width: 34em; padding: 3em 1.5em; color: #1E2B28; background: #F3F5F2; ")
        append("font-family: Georgia, 'Times New Roman', serif; font-size: 13pt; line-height: 1.7; }\n")
        append("h1 { font-weight: normal; font-size: 26pt; margin: 0; }\n")
        append(".about { font-family: Helvetica, Arial, sans-serif; font-size: 10pt; color: #4A5A55; margin: 0.4em 0 0; }\n")
        append(".rule { border-top: 2px solid #B0832F; margin: 1.6em 0; }\n")
        append("h2 { font-weight: normal; font-style: italic; font-size: 14pt; margin: 0 0 0.6em; }\n")
        append("audio { width: 100%; }\n")
        append(".letter { white-space: pre-wrap; margin: 0; }\n")
        append(".to { margin: 0 0 0.8em; }\n")
        append(".signed { text-align: right; margin: 1em 0 0; }\n")
        append("section + section { margin-top: 2.4em; }\n")
        append("@media print { body { background: none; padding: 0; } .listen { display: none; } ")
        append("section { break-inside: avoid; } }\n")
        append("</style>\n</head>\n<body>\n")

        append("<h1>").append(title).append("</h1>\n")
        val about = buildList {
            if (content.updatedAtEpochSeconds > 0) add("Written on ${KitTextExport.longDate(content.updatedAtEpochSeconds)}.")
            if (openedWith.isNotBlank()) add(ShareCardSvg.escape(openedWith))
        }
        if (about.isNotEmpty()) append("<p class=\"about\">").append(about.joinToString(" ")).append("</p>\n")
        append("<div class=\"rule\"></div>\n")

        content.voice?.let { voice ->
            val wav = Wav.encode(voice.samples(), voice.sampleRate)
            append("<section class=\"listen\">\n<h2>In ")
            append(if (name.isEmpty()) "their" else "$owner&apos;s").append(" own voice</h2>\n")
            append("<audio controls preload=\"metadata\" src=\"data:audio/wav;base64,")
            append(Base64Text.encode(wav)).append("\"></audio>\n</section>\n")
        }
        for (letter in letters) {
            append("<section>\n")
            val recipient = letter.recipient.trim()
            if (recipient.isNotEmpty()) append("<p class=\"to\">To ").append(ShareCardSvg.escape(recipient))
                .append(",</p>\n")
            append("<p class=\"letter\">").append(ShareCardSvg.escape(letter.body.trim())).append("</p>\n")
            append("<p class=\"signed\">— ").append(owner).append("</p>\n</section>\n")
        }
        append("</body>\n</html>\n")
    }
}
