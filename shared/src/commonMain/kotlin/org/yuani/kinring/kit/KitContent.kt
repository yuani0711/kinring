package org.yuani.kinring.kit

import org.yuani.kinring.voice.VoiceNote

/**
 * One thing the owner wants their family to have.
 *
 * @property title a short label, such as "Phone passcode".
 * @property body the information itself, or the text of a letter.
 * @property recipient who a [KitCategory.LETTER] is addressed to; empty
 *   otherwise. This is a label only: everyone who opens the kit can read
 *   every entry.
 */
data class KitEntry(
    val category: KitCategory,
    val title: String,
    val body: String,
    val recipient: String = "",
)

/**
 * Everything inside a kit, before encryption.
 *
 * @property ownerName who prepared the kit, shown to the family.
 * @property updatedAtEpochSeconds when the content was last changed.
 * @property voice a recorded message for the family, if the owner left one.
 */
data class KitContent(
    val ownerName: String,
    val updatedAtEpochSeconds: Long,
    val entries: List<KitEntry>,
    val voice: VoiceNote? = null,
)
