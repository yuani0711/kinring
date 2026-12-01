package org.yuani.kinring.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.yuani.kinring.flow.ShareCollector
import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitException
import org.yuani.kinring.kit.KitVault

/** Whether gathering ends by opening the kit or by a drill. */
enum class GatherMode { OPEN, DRILL }

/**
 * Gather share codes, watch progress, then open the kit or run a drill.
 * A drill never shows the contents.
 */
@Composable
fun GatherScreen(mode: GatherMode, vault: KitVault, kitFile: ByteArray?) {
    if (kitFile == null) {
        Text("Create a kit on the Create tab first.")
        return
    }

    var text by remember { mutableStateOf("") }
    var opened by remember { mutableStateOf<KitContent?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val gathered = remember(text) { ShareCollector.collect(text) }
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (mode == GatherMode.OPEN) {
                "Paste or type the share codes you have, one per line."
            } else {
                "Check that these shares would open the kit, without opening it."
            },
        )
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                opened = null
                message = null
            },
            label = { Text("Share codes") },
            minLines = 4,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(Messages.progress(gathered.progress), style = MaterialTheme.typography.titleSmall)
        for (problem in gathered.problems) ErrorText(Messages.line(problem))

        Button(
            enabled = gathered.isComplete && !busy,
            onClick = {
                busy = true
                scope.launch {
                    try {
                        if (mode == GatherMode.OPEN) {
                            opened = vault.open(kitFile, gathered.shares)
                        } else {
                            message = Messages.drill(vault.drill(kitFile, gathered.shares))
                        }
                    } catch (failure: KitException) {
                        message = Messages.openFailure(failure.reason)
                    } finally {
                        busy = false
                    }
                }
            },
        ) { Text(if (mode == GatherMode.OPEN) "Open kit" else "Run drill") }

        message?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        opened?.let { KitContents(it) }
    }
}

@Composable
private fun KitContents(content: KitContent) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val owner = content.ownerName.ifBlank { "Someone" }
        Text("$owner left you this.", style = MaterialTheme.typography.titleLarge)
        for (entry in content.entries) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${Messages.category(entry.category)} · ${entry.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (entry.recipient.isNotBlank()) {
                        Text("For ${entry.recipient}", style = MaterialTheme.typography.labelMedium)
                    }
                    Text(entry.body, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
