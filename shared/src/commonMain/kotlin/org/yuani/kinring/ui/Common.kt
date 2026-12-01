package org.yuani.kinring.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** The three tabs of the first version. */
enum class Tab(val label: String) {
    CREATE("Create"),
    OPEN("Open"),
    DRILL("Drill"),
}

@Composable
fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Kinring", style = MaterialTheme.typography.headlineMedium)
        Text(
            "One key, held together by the people you trust.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (tab in Tab.entries) {
            if (tab == selected) {
                Button(onClick = { onSelect(tab) }) { Text(tab.label) }
            } else {
                OutlinedButton(onClick = { onSelect(tab) }) { Text(tab.label) }
            }
        }
    }
}

@Composable
fun UnsupportedPlatform() {
    Text(
        "Encryption is not available on this platform yet. " +
            "Use the desktop or Android version for now.",
        color = MaterialTheme.colorScheme.error,
    )
}

/** A short line of red text for a problem the user can fix. */
@Composable
fun ErrorText(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}
