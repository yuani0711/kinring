package org.yuani.kinring.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.kit.CreatedKit
import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitEntry
import org.yuani.kinring.kit.KitVault
import org.yuani.kinring.qr.ShareQr
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val MAX_SHARES = 10

/** Fill in a few entries, choose who is needed, and create a kit. */
@Composable
fun CreateScreen(vault: KitVault, kit: CreatedKit?, onCreated: (CreatedKit) -> Unit) {
    var owner by remember { mutableStateOf("") }
    var unlock by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var letter by remember { mutableStateOf("") }
    var threshold by remember { mutableStateOf(3) }
    var shareCount by remember { mutableStateOf(5) }
    var sealed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(owner, { owner = it }, label = { Text("Your name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            unlock, { unlock = it },
            label = { Text("How to unlock your phone") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            email, { email = it },
            label = { Text("Your main email account") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            letter, { letter = it },
            label = { Text("A letter to your family") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        Counter(
            label = "People who hold a share",
            value = shareCount,
            range = 2..MAX_SHARES,
            onChange = {
                shareCount = it
                threshold = threshold.coerceAtMost(it)
            },
        )
        Counter(
            label = "Needed to open the kit",
            value = threshold,
            range = 2..shareCount,
            onChange = { threshold = it },
        )
        Text("Any $threshold of these $shareCount people, together, can open the kit.")

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(checked = sealed, onCheckedChange = { sealed = it })
            Text("Also require a sealed share, kept in a bank box or with a lawyer")
        }

        Button(
            enabled = !busy,
            onClick = {
                val entries = buildEntries(unlock, email, letter)
                if (entries.isEmpty()) {
                    error = "Write at least one entry."
                    return@Button
                }
                error = null
                busy = true
                scope.launch {
                    try {
                        val content = KitContent(owner.trim(), nowEpochSeconds(), entries)
                        onCreated(vault.create(content, threshold, shareCount, sealed))
                    } finally {
                        busy = false
                    }
                }
            },
        ) { Text(if (kit == null) "Create kit" else "Create a new kit") }
        error?.let { ErrorText(it) }

        if (kit != null) {
            HorizontalDivider()
            ShareCards(kit)
        }
    }
}

@Composable
private fun Counter(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        TextButton(enabled = value > range.first, onClick = { onChange(value - 1) }) { Text("−") }
        Text("$value", style = MaterialTheme.typography.titleMedium)
        TextButton(enabled = value < range.last, onClick = { onChange(value + 1) }) { Text("+") }
    }
}

/** One card per share, then every code in one block for easy copying. */
@Composable
private fun ShareCards(kit: CreatedKit) {
    val cards = remember(kit) { kit.shares.map { Triple(it, ShareCode.encode(it), ShareQr.encode(it)) } }

    Text("Give one card to each person.", style = MaterialTheme.typography.titleMedium)
    for ((share, code, qr) in cards) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(Messages.shareTitle(share), style = MaterialTheme.typography.titleMedium)
                QrImage(qr)
                SelectionContainer {
                    Text(code, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    Text("All codes, one per line. Copy some into the Open or Drill tab to try them.")
    SelectionContainer {
        Text(
            cards.joinToString("\n") { it.second },
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun buildEntries(unlock: String, email: String, letter: String): List<KitEntry> = listOfNotNull(
    unlock.trim().takeIf { it.isNotEmpty() }?.let { KitEntry(KitCategory.DEVICE_UNLOCK, "Phone", it) },
    email.trim().takeIf { it.isNotEmpty() }?.let { KitEntry(KitCategory.EMAIL, "Main email", it) },
    letter.trim().takeIf { it.isNotEmpty() }?.let { KitEntry(KitCategory.LETTER, "To my family", it, "Family") },
)

@OptIn(ExperimentalTime::class)
private fun nowEpochSeconds(): Long = Clock.System.now().epochSeconds
