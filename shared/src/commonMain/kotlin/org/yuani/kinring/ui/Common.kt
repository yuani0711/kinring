package org.yuani.kinring.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.yuani.kinring.ui.theme.KinringColors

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

/** Where a step stands, for the dot on the rail. */
enum class StepState { DONE, CURRENT, UPCOMING }

/**
 * One step on a vertical rail: a numbered dot, a line down to the next
 * step, and the step's content beside it. The whole sequence can be seen
 * at a glance, nothing is folded away, and a finished step shows a tick.
 *
 * The line is drawn behind the row rather than measured, so steps can hold
 * any content, text fields included.
 */
@Composable
fun Step(
    number: Int,
    title: String,
    state: StepState,
    last: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val rail = if (state == StepState.DONE) KinringColors.Moss else KinringColors.Line
    Row(
        modifier = Modifier.fillMaxWidth().drawBehind {
            if (!last) {
                val x = (STEP_DOT / 2).toPx()
                drawLine(
                    color = rail,
                    start = Offset(x, (STEP_DOT + 6.dp).toPx()),
                    end = Offset(x, size.height - 6.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StepDot(number, state)
        Column(
            modifier = Modifier.weight(1f).padding(bottom = if (last) 0.dp else 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = if (state == StepState.UPCOMING) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                modifier = Modifier.padding(top = 4.dp),
            )
            content()
        }
    }
}

private val STEP_DOT = 36.dp

@Composable
private fun StepDot(number: Int, state: StepState) {
    val fill = when (state) {
        StepState.DONE -> KinringColors.Moss
        StepState.CURRENT -> KinringColors.MossPale
        StepState.UPCOMING -> KinringColors.Mist
    }
    Box(
        modifier = Modifier
            .size(STEP_DOT)
            .clip(CircleShape)
            .background(fill)
            .then(
                if (state == StepState.UPCOMING) Modifier.border(
                    1.5.dp,
                    KinringColors.Line,
                    CircleShape
                ) else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (state == StepState.DONE) {
            Canvas(modifier = Modifier.size(14.dp)) {
                val tick = Path().apply {
                    moveTo(size.width * 0.05f, size.height * 0.55f)
                    lineTo(size.width * 0.38f, size.height * 0.88f)
                    lineTo(size.width * 0.95f, size.height * 0.15f)
                }
                drawPath(tick, KinringColors.Paper, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
            }
        } else {
            Text(
                "$number",
                style = MaterialTheme.typography.titleSmall,
                color = if (state == StepState.CURRENT) KinringColors.MossDeep else KinringColors.InkSoft,
            )
        }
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
fun Modifier.paneScroll(): Modifier =
    fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 48.dp)

/**
 * A column that scrolls on its own, like [paneScroll], but centres its
 * content vertically while it is shorter than the column.
 */
@Composable
fun CenteredPane(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            content = content,
        )
    }
}

/**
 * A small round "i" that shows or hides an explanation. A tap rather than
 * a hover, so it works the same with a finger as with a mouse, and for
 * anyone who never thinks to hover.
 */
@Composable
fun InfoButton(expanded: Boolean, label: String, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (expanded) KinringColors.Moss else Color.Transparent)
            .border(1.5.dp, KinringColors.Moss, CircleShape)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { contentDescription = if (expanded) "Hide: $label" else "Explain: $label" },
        contentAlignment = Alignment.Center,
    ) {
        // Drawn rather than typed: a glyph sits on its font's baseline and
        // side bearings, so a letter "i" never lands in the optical centre.
        val ink = if (expanded) KinringColors.Paper else KinringColors.Moss
        Canvas(Modifier.size(14.dp)) {
            val w = size.width
            val stroke = w * 0.16f
            drawCircle(ink, radius = stroke * 0.68f, center = Offset(w / 2, w * 0.16f))
            drawLine(
                ink,
                start = Offset(w / 2, w * 0.44f),
                end = Offset(w / 2, w * 0.92f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * A click handler that runs [block] in this scope, for actions that wait
 * on the person, such as a file dialog, which on Android answers later.
 */
fun CoroutineScope.launchOnClick(block: suspend CoroutineScope.() -> Unit): () -> Unit = { launch(block = block) }
