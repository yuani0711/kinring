package org.yuani.kinring.kit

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
 */
data class KitContent(
    val ownerName: String,
    val updatedAtEpochSeconds: Long,
    val entries: List<KitEntry>,
)
