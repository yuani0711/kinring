package org.yuani.kinring.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.yuani.kinring.qr.QrCode
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.ui.theme.KinringColors

private const val GROUPS_PER_ROW = 3

/**
 * One share as a physical card: a brass edge, the QR code on the left,
 * and the code on the right in rows of three groups, so a person copying
 * it by hand can keep their place. Laid out side by side so a whole set
 * of cards can be looked over without much scrolling.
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
        Column(modifier = Modifier.width(6.dp).fillMaxHeight().background(edge)) {}
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 14.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (share.isSealed) WaxSeal(side = 36.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(Messages.shareTitle(share), style = MaterialTheme.typography.titleMedium)
                    Text(
                        Messages.shareRequirement(share),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CopyButton(code)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                QrImage(qr, side = 132.dp)
                CodeGrid(code)
            }
        }
    }
}

/**
 * Copies [text] and then says "Copied". The code comes out on one line
 * with its hyphens, exactly as Open and Practice expect it.
 */
@Suppress("DEPRECATION")
@Composable
fun CopyButton(text: String, label: String = "Copy") {
    val clipboard = LocalClipboardManager.current
    var copied by remember(text) { mutableStateOf(false) }
    TextButton(onClick = {
        clipboard.setText(AnnotatedString(text))
        copied = true
    }) {
        Text(if (copied) "Copied" else label, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * The code as a fixed grid: every group is four characters in a
 * monospaced face, so columns line up exactly. It is not selectable:
 * a selection would copy six lines, which is not a code. The copy
 * button gives the code in its one-line form instead.
 */
@Composable
fun CodeGrid(code: String) {
    val rows = code.split('-').chunked(GROUPS_PER_ROW)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (row in rows) {
            Text(
                row.joinToString("  "),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                softWrap = false,
            )
        }
    }
}
