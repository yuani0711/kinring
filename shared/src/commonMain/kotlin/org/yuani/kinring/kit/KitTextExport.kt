package org.yuani.kinring.kit

/**
 * Writes an opened kit as plain text, so the family can keep it, print it
 * or paste it elsewhere once it is open.
 *
 * Practical entries come first and letters last, matching the screen.
 */
object KitTextExport {
    /**
     * @param openedWith which cards opened the kit, as the app says it;
     *   kept with the copy so the family knows which cards worked.
     */
    fun format(content: KitContent, openedWith: String = ""): String {
        val (letters, practical) = content.entries.partition { it.category == KitCategory.LETTER }
        val blocks = mutableListOf<String>()

        val owner = content.ownerName.trim()
        val heading = if (owner.isEmpty()) "What was left for you" else "What $owner left for you"
        blocks += buildList {
            add(heading)
            if (content.updatedAtEpochSeconds > 0) add("Updated ${isoDate(content.updatedAtEpochSeconds)}")
            if (openedWith.isNotBlank()) add(openedWith)
        }.joinToString("\n")

        for (entry in practical) {
            blocks += "${entry.category.displayName}: ${entry.title}\n${entry.body}"
        }
        for (letter in letters) {
            val recipient = letter.recipient.trim()
            blocks += if (recipient.isEmpty()) letter.body else "To $recipient\n${letter.body}"
        }
        return blocks.joinToString(separator = "\n\n", postfix = "\n")
    }

    /**
     * The UTC calendar date of [epochSeconds] as YYYY-MM-DD.
     *
     * Uses Howard Hinnant's days-to-civil algorithm, so no date library
     * is needed and the result is the same on every platform.
     */
    internal fun isoDate(epochSeconds: Long): String {
        val days = epochSeconds.floorDiv(SECONDS_PER_DAY) + DAYS_FROM_YEAR_0_TO_1970
        val era = days.floorDiv(DAYS_PER_ERA)
        val dayOfEra = days - era * DAYS_PER_ERA
        val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36524 - dayOfEra / 146096) / 365
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val monthIndex = (5 * dayOfYear + 2) / 153
        val day = dayOfYear - (153 * monthIndex + 2) / 5 + 1
        val month = if (monthIndex < 10) monthIndex + 3 else monthIndex - 9
        val year = yearOfEra + era * 400 + if (month <= 2) 1 else 0
        return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-" +
                day.toString().padStart(2, '0')
    }

    /** The UTC date of [epochSeconds] for people to read, as "3 December 2026". */
    fun longDate(epochSeconds: Long): String {
        val (year, month, day) = isoDate(epochSeconds).split('-').map { it.toInt() }
        return "$day ${MONTHS[month - 1]} $year"
    }

    private val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    private const val SECONDS_PER_DAY = 86_400L
    private const val DAYS_FROM_YEAR_0_TO_1970 = 719_468L
    private const val DAYS_PER_ERA = 146_097L
}
