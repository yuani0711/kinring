package org.yuani.kinring.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * The three things a person can do. The code calls the last one a drill,
 * as the design document does; people see the plainer word "Practice".
 */
enum class Tab(val label: String) {
    PREPARE("Create"),
    OPEN("Open"),
    DRILL("Practice"),
}

@Composable
fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RingMark()
        Column {
            Text("Kinring", style = MaterialTheme.typography.headlineSmall)
            Text(
                "One key, held together by the people you trust.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A segmented control: one pill split into equal parts, with the
 * selected part marked by a darker pill that slides to it.
 */
@Composable
fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        val slot = maxWidth / Tab.entries.size
        val offset by animateDpAsState(
            targetValue = slot * selected.ordinal,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            label = "tabIndicator",
        )
        Box(
            modifier = Modifier
                .offset(x = offset)
                .width(slot)
                .height(TAB_HEIGHT)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            for (tab in Tab.entries) {
                val isSelected = tab == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    label = "tabText",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(TAB_HEIGHT)
                        .clip(CircleShape)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(tab.label, style = MaterialTheme.typography.labelLarge, color = textColor)
                }
            }
        }
    }
}

private val TAB_HEIGHT = 48.dp

/** A numbered step heading; used only where the content is a real sequence. */
@Composable
fun StepHeading(number: Int, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun UnsupportedPlatform() {
    Text(
        "Kinring can't encrypt on this platform yet. Use the desktop or Android app for now.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.error,
    )
}

/** A line of text for a problem the person can fix. */
@Composable
fun ErrorText(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

/**
 * Brings [content] in the way ink settles into paper: it starts blurred
 * and faint, a little low, and comes into focus. Runs once per [key].
 */
@Composable
fun InkIn(key: Any, content: @Composable () -> Unit) {
    val focus = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { focus.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing)) }
    Box(
        modifier = Modifier
            .blur(radius = (10f * (1f - focus.value)).dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
            .graphicsLayer {
                alpha = focus.value
                translationY = (1f - focus.value) * 16.dp.toPx()
            },
    ) { content() }
}

/** A file name made from a person's name, with characters files forbid removed. */
fun fileStem(ownerName: String): String {
    val cleaned = ownerName.trim().filterNot { it in "/\\:*?\"<>|" || it.isISOControl() }
    return if (cleaned.isEmpty()) "Kinring kit" else "$cleaned's kit"
}

/**
 * One column of a two-column screen: full height, scrolling on its own,
 * with room at the bottom so the last item is not flush with the edge.
 */
@Composable
fun Modifier.paneScroll(): Modifier = fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 48.dp)
