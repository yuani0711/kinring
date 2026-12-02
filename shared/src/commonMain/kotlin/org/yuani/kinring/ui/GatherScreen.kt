package org.yuani.kinring.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.yuani.kinring.flow.ShareCollector
import org.yuani.kinring.kit.DrillResult
import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitEntry
import org.yuani.kinring.kit.KitException
import org.yuani.kinring.kit.KitTextExport
import org.yuani.kinring.kit.KitVault
import org.yuani.kinring.platform.FileAccess

/** Whether gathering ends by opening the kit or by practising. */
enum class GatherMode { OPEN, DRILL }

/**
 * Gather cards around the ring, then open the kit or practise.
 * Practice never shows the contents.
 *
 * On a wide window the cards are typed on the left and the ring and the
 * result sit on the right, so nothing moves out of sight. On a narrow
 * one everything is in a single column and the result is scrolled into
 * view when it appears.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GatherScreen(
    mode: GatherMode,
    vault: KitVault,
    kitFile: ByteArray?,
    kitName: String,
    files: FileAccess?,
    onKitFile: (ByteArray, String) -> Unit,
    wide: Boolean,
) {
    if (kitFile == null) {
        NoKit(vault, files, onKitFile)
        return
    }
    var pickError by remember { mutableStateOf<String?>(null) }

    // The typed codes survive switching tabs; what was opened does not,
    // so a kit never stays on screen after someone walks away from it.
    var text by rememberSaveable { mutableStateOf("") }
    var opened by remember { mutableStateOf<KitContent?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var passed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val gathered = remember(text) { ShareCollector.collect(text) }
    val ring = gathered.ringState()
    val scope = rememberCoroutineScope()
    val result = remember { BringIntoViewRequester() }
    val ringSide by animateDpAsState(if (opened != null) 150.dp else 260.dp, tween(600), label = "ringSide")

    LaunchedEffect(opened, message) {
        if (opened != null || message != null) result.bringIntoView()
    }

    fun reset() {
        opened = null
        message = null
        passed = false
    }

    val intro: @Composable () -> Unit = {
        if (files != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Kit: $kitName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { pickError = pickKit(vault, files, onKitFile) }) {
                    Text("Open a different kit", style = MaterialTheme.typography.labelLarge)
                }
            }
            pickError?.let { ErrorText(it) }
        }
        Text(
            if (mode == GatherMode.OPEN) {
                "Bring the cards together. Type or paste each code on its own line, in any order."
            } else {
                "Check that the cards still work, without opening the kit. Nothing inside is shown."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    val entry: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    reset()
                },
                label = { Text("Card codes") },
                minLines = 5,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
            for (problem in gathered.problems) ErrorText(Messages.line(problem))
            Button(
                enabled = gathered.isComplete && !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            if (mode == GatherMode.OPEN) {
                                opened = vault.open(kitFile, gathered.shares)
                            } else {
                                val checked = vault.drill(kitFile, gathered.shares)
                                passed = checked == DrillResult.PASSED
                                message = Messages.practice(checked)
                            }
                        } catch (failure: KitException) {
                            message = Messages.openFailure(failure.reason)
                        } finally {
                            busy = false
                        }
                    }
                },
            ) {
                Text(
                    if (mode == GatherMode.OPEN) "Open the kit" else "Check the cards",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
    val outcome: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(result),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            message?.let {
                if (passed) {
                    Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                } else {
                    ErrorText(it)
                }
            }
            opened?.let { content ->
                InkIn(content) {
                    KitContents(
                        content = content,
                        files = files,
                        onClose = {
                            text = ""
                            reset()
                        },
                    )
                }
            }
        }
    }

    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                intro()
                entry()
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                KeyRing(ring, side = ringSide)
                outcome()
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            intro()
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                KeyRing(ring, side = ringSide.coerceAtMost(240.dp))
            }
            entry()
            outcome()
        }
    }
}

/** Shown when there is no kit in memory: make one, or open a saved file. */
@Composable
private fun NoKit(vault: KitVault, files: FileAccess?, onKitFile: (ByteArray, String) -> Unit) {
    var error by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            if (files != null) {
                "Open the kit file first. It is the file saved when the kit was made, " +
                    "named something like \"Mei's kit.kinring\"."
            } else {
                "There is no kit yet. Make one under Create, then come back with its cards."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        if (files != null) {
            Button(
                modifier = Modifier.heightIn(min = 52.dp),
                onClick = { error = pickKit(vault, files, onKitFile) },
            ) { Text("Open a kit file", style = MaterialTheme.typography.labelLarge) }
        }
        error?.let { ErrorText(it) }
    }
}

/**
 * Asks for a kit file and hands it on if it is one this version can read.
 *
 * @return a message to show if the file was not a usable kit; null if a
 *   kit was opened or the person cancelled.
 */
private fun pickKit(vault: KitVault, files: FileAccess, onKitFile: (ByteArray, String) -> Unit): String? {
    val picked = files.open() ?: return null
    return try {
        vault.inspect(picked.bytes)
        onKitFile(picked.bytes, picked.name)
        null
    } catch (failure: KitException) {
        Messages.openFailure(failure.reason)
    }
}

/**
 * The opened kit: practical entries first, letters last and given room,
 * then a way to keep a copy and a way to put it away.
 */
@Composable
private fun KitContents(content: KitContent, files: FileAccess?, onClose: () -> Unit) {
    val owner = content.ownerName.ifBlank { "Someone who loves you" }
    val (letters, practical) = content.entries.partition { it.category == KitCategory.LETTER }
    var saved by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("$owner left this for you", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Updated ${KitTextExport.isoDate(content.updatedAtEpochSeconds)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        for (entry in practical) PracticalEntry(entry)
        for (entry in letters) LetterEntry(entry)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
            if (files != null) {
                Button(
                    modifier = Modifier.heightIn(min = 52.dp),
                    onClick = {
                        val text = KitTextExport.format(content)
                        files.save("${fileStem(content.ownerName)}.txt", text.encodeToByteArray())?.let {
                            saved = "Saved as $it. Anyone who finds that file can read it, so keep it somewhere private."
                        }
                    },
                ) { Text("Save as text", style = MaterialTheme.typography.labelLarge) }
            }
            OutlinedButton(modifier = Modifier.heightIn(min = 52.dp), onClick = onClose) {
                Text("Close the kit", style = MaterialTheme.typography.labelLarge)
            }
        }
        saved?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PracticalEntry(entry: KitEntry) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            Messages.category(entry.category),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(entry.title, style = MaterialTheme.typography.titleMedium)
        Text(entry.body, style = MaterialTheme.typography.bodyLarge)
    }
}

/** A letter gets a quieter, more generous treatment than a password. */
@Composable
private fun LetterEntry(entry: KitEntry) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (entry.recipient.isNotBlank()) "To ${entry.recipient}" else entry.title,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(entry.body, style = MaterialTheme.typography.bodyLarge)
    }
}
