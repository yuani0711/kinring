package org.yuani.kinring.platform

import java.awt.FileDialog
import java.awt.Frame
import java.io.File

/**
 * The desktop's native save and open dialogs.
 *
 * [FileDialog] uses the system dialog on macOS and Windows, which looks
 * right and remembers recent folders. Compose for Desktop runs on the AWT
 * event thread, so the modal dialog can be shown straight from a click.
 */
internal class AwtFileAccess : FileAccess {
    override suspend fun save(suggestedName: String, bytes: ByteArray): String? {
        val dialog = FileDialog(null as Frame?, "Save", FileDialog.SAVE)
        dialog.file = suggestedName
        dialog.isVisible = true
        val directory = dialog.directory ?: return null
        val name = dialog.file ?: return null
        File(directory, name).writeBytes(bytes)
        return name
    }

    override suspend fun open(maxBytes: Int): PickedFile? {
        val dialog = FileDialog(null as Frame?, "Open", FileDialog.LOAD)
        dialog.isVisible = true
        val directory = dialog.directory ?: return null
        val name = dialog.file ?: return null
        val file = File(directory, name)
        if (file.length() > maxBytes) return PickedFile(name, ByteArray(0), tooLarge = true)
        return PickedFile(name, file.readBytes())
    }
}
