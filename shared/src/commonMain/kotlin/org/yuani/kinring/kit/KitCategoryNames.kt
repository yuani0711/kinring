package org.yuani.kinring.kit

/** How a category is named to people, in the app and in exported text. */
val KitCategory.displayName: String
    get() = when (this) {
        KitCategory.OTHER -> "Other"
        KitCategory.DEVICE_UNLOCK -> "Unlocking devices"
        KitCategory.EMAIL -> "Email"
        KitCategory.ACCOUNTS -> "Accounts"
        KitCategory.PHOTOS_AND_FILES -> "Photos and files"
        KitCategory.SUBSCRIPTIONS -> "Subscriptions"
        KitCategory.FINANCES -> "Finances"
        KitCategory.LETTER -> "Letter"
    }
