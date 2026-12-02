package org.yuani.kinring.platform

/**
 * Saving and opening files, which every platform does differently.
 *
 * The shared code decides what goes into a file; the platform only shows
 * its own save or open dialog and moves the bytes.
 */
interface FileAccess {
    /**
     * Asks the person where to save [bytes], suggesting [suggestedName].
     *
     * @return the name the file was saved under, or null if they cancelled.
     */
    fun save(suggestedName: String, bytes: ByteArray): String?

    /**
     * Asks the person to pick a file.
     *
     * @return the chosen file, or null if they cancelled.
     */
    fun open(): PickedFile?
}

/** A file the person picked: its name, for display, and its contents. */
class PickedFile(val name: String, val bytes: ByteArray)
