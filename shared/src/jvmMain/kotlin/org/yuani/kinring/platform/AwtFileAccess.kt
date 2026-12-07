package org.yuani.kinring.platform

import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * The desktop's native save and open dialogs.
 *
 * [FileDialog] uses the system dialog on macOS and Windows, which looks
 * right and remembers recent folders. A modal dialog runs its own event
 * loop until it closes, so it must not be shown from inside a coroutine
 * that Compose is dispatching: Compose's dispatcher would then be entered
 * again from within itself, which breaks it. Each dialog is therefore
 * shown in a fresh event of its own, and the coroutine resumes when the
 * dialog has closed.
 */
internal class AwtFileAccess : FileAccess {
    override suspend fun save(suggestedName: String, bytes: ByteArray): String? = onOwnEvent {
        val dialog = FileDialog(null as Frame?, "Save", FileDialog.SAVE)
        dialog.file = suggestedName
        dialog.isVisible = true
        val directory = dialog.directory
        val name = dialog.file
        if (directory == null || name == null) {
            null
        } else {
            File(directory, name).writeBytes(bytes)
            name
        }
    }

    override suspend fun open(maxBytes: Int): PickedFile? = onOwnEvent {
        val dialog = FileDialog(null as Frame?, "Open", FileDialog.LOAD)
        dialog.isVisible = true
        val directory = dialog.directory
        val name = dialog.file
        if (directory == null || name == null) {
            null
        } else {
            val file = File(directory, name)
            if (file.length() > maxBytes) PickedFile(name, ByteArray(0), tooLarge = true) else PickedFile(name, file.readBytes())
        }
    }

    /** Runs [block] as a separate AWT event and resumes with its result. */
    private suspend fun <T> onOwnEvent(block: () -> T): T = suspendCoroutine { continuation ->
        EventQueue.invokeLater {
            val result = runCatching(block)
            result.fold(continuation::resume, continuation::resumeWithException)
        }
    }
}
