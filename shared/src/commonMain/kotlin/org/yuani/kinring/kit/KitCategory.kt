package org.yuani.kinring.kit

enum class KitCategory(val code: Int) {
    OTHER(0),
    DEVICE_UNLOCK(1),
    EMAIL(2),
    ACCOUNTS(3),
    PHOTOS_AND_FILES(4),
    SUBSCRIPTIONS(5),
    FINANCES(6),
    LETTER(7),
    ;

    companion object {
        /** Unknown codes, written by a newer version, are kept as [OTHER]. */
        fun fromCode(code: Int): KitCategory = entries.firstOrNull { it.code == code } ?: OTHER
    }
}
