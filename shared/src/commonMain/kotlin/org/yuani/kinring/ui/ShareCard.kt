package org.yuani.kinring.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.yuani.kinring.qr.QrCode
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.ui.theme.KinringColors

private const val GROUPS_PER_ROW = 3

/**
 * One share as a physical card: a brass edge, the QR code, and the code
 * laid out in rows of three groups so a person copying it by hand can
 * keep their place.
 */
@Composable
fun ShareCard(share: KeyShare, code: String, qr: QrCode) {
    val edge = if (share.isSealed) KinringColors.Moss else KinringColors.Brass
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.width(8.dp).fillMaxHeight().background(edge)) {}
        Column(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Messages.shareTitle(share), style = MaterialTheme.typography.titleLarge)
                Text(
                    Messages.shareRequirement(share),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            QrImage(qr)
            CodeGrid(code)
        }
    }
}

@Composable
private fun CodeGrid(code: String) {
    val rows = code.split('-').chunked(GROUPS_PER_ROW)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        for (row in rows) {
            Text(
                row.joinToString("  "),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
