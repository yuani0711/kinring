package org.yuani.kinring.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.yuani.kinring.qr.QrCode
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.ui.theme.KinringColors


/**
 * One share as a physical card in a brass sleeve: the brass shows as a
 * spine down the left and follows the rounded corners exactly, because
 * the card's face is a second rounded panel laid on top of it rather
 * than a stripe clipped by the corners.
 *
 * The QR code sits on the left; the code sits on the right in rows of
 * three groups, so a person copying it by hand can keep their place,
 * with the copy action directly under it.
 */
@Composable
fun ShareCard(share: KeyShare, code: String, qr: QrCode) {
    val sleeve = if (share.isSealed) KinringColors.Wax else KinringColors.Brass
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = CardShape)
            .clip(CardShape)
            .background(sleeve)
            .padding(start = SPINE),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FaceShape)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (share.isSealed) WaxSeal(side = 36.dp)
                Column {
                    Text(Messages.shareTitle(share), style = MaterialTheme.typography.titleMedium)
                    Text(
                        Messages.shareRequirement(share),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                QrImage(qr, side = 136.dp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CodeGrid(code)
                    CopyButton(code, label = "Copy code")
                }
            }
        }
    }
}

/** How much of the brass sleeve shows down the left. */
private val SPINE = 6.dp

private val CardShape = RoundedCornerShape(16.dp)

/** The face's left corners are tighter by the spine's width, so the brass stays even round the curve. */
private val FaceShape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 16.dp, bottomEnd = 16.dp)

/**
 * Copies [text]. The code comes out on one line with its hyphens, exactly
 * as Open and Practice expect it.
 *
 * After a press the button fills with moss, shows a tick and "Copied" for
 * two seconds, then returns, so copying again needs no special state.
 * The button is outlined because copying is never the main action.
 */
@Suppress("DEPRECATION")
@Composable
fun CopyButton(text: String, label: String = "Copy", modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(text) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_MILLIS)
            copied = false
        }
    }
    val container by animateColorAsState(
        if (copied) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        label = "copied",
    )
    OutlinedButton(
        modifier = modifier,
        onClick = {
            clipboard.setText(AnnotatedString(text))
            copied = true
        },
        colors = ButtonDefaults.outlinedButtonColors(containerColor = container),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    ) {
        if (copied) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val tick = Path().apply {
                    moveTo(size.width * 0.05f, size.height * 0.55f)
                    lineTo(size.width * 0.38f, size.height * 0.88f)
                    lineTo(size.width * 0.95f, size.height * 0.15f)
                }
                drawPath(tick, KinringColors.Moss, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
            Spacer(Modifier.width(8.dp))
        }
        Text(if (copied) "Copied" else label, style = MaterialTheme.typography.labelLarge)
    }
}

private const val COPIED_MILLIS = 2_000L

/**
 * The code as a fixed grid: every group is four characters in a
 * monospaced face, so columns line up exactly. Three groups a row where
 * they fit, otherwise two, measured rather than guessed: a row that does
 * not fit is cut off, and a code missing six groups looks complete. It is
 * not selectable: a selection would copy several lines, which is not a
 * code. The copy button gives the code in its one-line form instead.
 */
@Composable
fun CodeGrid(code: String) {
    val groups = code.split('-')
    val style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints {
        val wide = measurer.measure(List(3) { "0000" }.joinToString(GAP), style).size.width
        val perRow = if (wide <= constraints.maxWidth) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (row in groups.chunked(perRow)) {
                Text(row.joinToString(GAP), style = style, softWrap = false)
            }
        }
    }
}

private const val GAP = "  "
