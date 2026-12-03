package org.yuani.kinring.platform

/**
 * Saving and opening files, which every platform does differently.
 *
 * The shared code decides what goes into a file; the platform only shows
 * its own save or open dialog and moves the bytes. Both calls suspend:
 * on the desktop the dialog is modal, but on Android the system picker
 * answers later, as an activity result.
 */
interface FileAccess {
    /**
     * Asks the person where to save [bytes], suggesting [suggestedName].
     *
     * @return the name the file was saved under, or null if they cancelled.
     */
    suspend fun save(suggestedName: String, bytes: ByteArray): String?

    /**
     * Asks the person to pick a file, reading it only if it is at most
     * [maxBytes] long, so a huge file never reaches memory.
     *
     * @return the chosen file, or null if they cancelled.
     */
    suspend fun open(maxBytes: Int): PickedFile?
}

/**
 * A file the person picked: its name, for display, and its contents.
 * A file over the size limit comes back with [tooLarge] set and no bytes.
 */
class PickedFile(val name: String, val bytes: ByteArray, val tooLarge: Boolean = false)
