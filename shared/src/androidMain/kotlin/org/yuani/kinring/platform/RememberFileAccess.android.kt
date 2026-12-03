package org.yuani.kinring.platform

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android's system file picker (the Storage Access Framework): the person
 * chooses where a file goes, or which file to open, in Files, Downloads
 * or Drive, and the app needs no storage permission.
 *
 * Without it, a kit could only reach Android as pasted text, and a kit
 * with a voice message is megabytes of text: too long for a messenger or
 * the emulator's clipboard.
 */
@Composable
actual fun rememberFileAccess(services: PlatformServices): FileAccess? {
    val resolver = LocalContext.current.applicationContext.contentResolver
    val access = remember(resolver) { SafFileAccess(resolver) }
    val saver = rememberLauncherForActivityResult(CreateDocument()) { access.answered(it) }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { access.answered(it) }
    SideEffect { access.attach(saver, opener) }
    return access
}

/** ACTION_CREATE_DOCUMENT with the type chosen per file, from its name. */
private class CreateDocument : ActivityResultContract<String, Uri?>() {
    override fun createIntent(context: Context, input: String): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(mimeType(input))
            .putExtra(Intent.EXTRA_TITLE, input)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null

    private fun mimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "html" -> "text/html"
        "txt" -> "text/plain"
        // A kit has no registered type; a generic one keeps its name as given.
        else -> "application/octet-stream"
    }
}

/**
 * Bridges the picker, which answers through an activity result, to the
 * suspending [FileAccess]. One picker is open at a time, so one pending
 * answer is enough.
 */
private class SafFileAccess(private val resolver: ContentResolver) : FileAccess {
    private var saver: ActivityResultLauncher<String>? = null
    private var opener: ActivityResultLauncher<Array<String>>? = null
    private var pending: CompletableDeferred<Uri?>? = null

    fun attach(saver: ActivityResultLauncher<String>, opener: ActivityResultLauncher<Array<String>>) {
        this.saver = saver
        this.opener = opener
    }

    fun answered(uri: Uri?) {
        pending?.complete(uri)
        pending = null
    }

    private suspend fun ask(launch: () -> Unit): Uri? {
        pending?.complete(null)
        val answer = CompletableDeferred<Uri?>()
        pending = answer
        launch()
        return answer.await()
    }

    override suspend fun save(suggestedName: String, bytes: ByteArray): String? {
        val launcher = saver ?: return null
        val uri = ask { launcher.launch(suggestedName) } ?: return null
        withContext(Dispatchers.IO) {
            // "wt" truncates, in case the person chose an existing file.
            val stream = resolver.openOutputStream(uri, "wt") ?: error("Cannot write to $uri")
            stream.use { it.write(bytes) }
        }
        return displayName(uri) ?: suggestedName
    }

    override suspend fun open(maxBytes: Int): PickedFile? {
        val launcher = opener ?: return null
        // Any file: a kit has no type of its own that providers know.
        val uri = ask { launcher.launch(arrayOf("*/*")) } ?: return null
        val name = displayName(uri) ?: "the chosen file"
        return withContext(Dispatchers.IO) {
            val stream = resolver.openInputStream(uri) ?: error("Cannot read $uri")
            // Read one byte past the limit rather than trusting the size a
            // provider reports, so a huge file never reaches memory.
            val bytes = stream.use { it.readNBytesCompat(maxBytes + 1) }
            if (bytes.size > maxBytes) PickedFile(name, ByteArray(0), tooLarge = true) else PickedFile(name, bytes)
        }
    }

    private fun displayName(uri: Uri): String? =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
}

/** Reads at most [limit] bytes; InputStream.readNBytes needs API 33. */
private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
