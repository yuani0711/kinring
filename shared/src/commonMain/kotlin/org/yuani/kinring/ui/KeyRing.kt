package org.yuani.kinring.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.yuani.kinring.flow.Gathered
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.ui.theme.KinringColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** How long a key takes to fill, and the ink to spread and fade. */
private const val INK_MILLIS = 900

/** How long the ring takes to close once enough cards are in. */
private const val CLOSE_MILLIS = 1400

/**
 * What the ring shows: one key per card that exists, in card order, so
 * card 2 always lights the second key whichever order cards arrive in.
 *
 * @property cardCount how many family cards the kit was split into.
 * @property needed how many family cards open it.
 * @property held the indices of the cards entered so far; the sealed
 *   card is [KeyShare.SEALED_INDEX].
 * @property sealedRequired whether the kit also needs its sealed card.
 * @property complete whether the cards held are enough to open the kit.
 */
class RingState(
    val cardCount: Int,
    val needed: Int,
    val held: Set<Int>,
    val sealedRequired: Boolean,
    val complete: Boolean,
) {
    /** Family cards held; the sealed card is counted separately. */
    val familyHeld: Int get() = held.count { it != KeyShare.SEALED_INDEX }
}

/** The ring for what has been gathered, or null before any valid card. */
fun Gathered.ringState(): RingState? {
    val first = shares.firstOrNull() ?: return null
    return RingState(
        cardCount = first.shareCount,
        needed = first.threshold,
        held = shares.map { it.index }.toSet(),
        sealedRequired = first.sealedRequired,
        complete = isComplete,
    )
}

/**
 * The ring that shows how close a family is to opening a kit.
 *
 * Every card has a key on the ring, starting at the top and going
 * clockwise in card order; the sealed card is a square seal after the
 * last key. When a card arrives its key fills with brass that spreads
 * outward and fades, like ink on paper. When enough cards are in, brass
 * runs once around the ring and the ring closes.
 */
@Composable
fun KeyRing(state: RingState?, side: Dp = 240.dp) {
    val closed by animateFloatAsState(
        targetValue = if (state?.complete == true) 1f else 0f,
        animationSpec = tween(CLOSE_MILLIS, easing = FastOutSlowInEasing),
        label = "ring",
    )
    val slots = slotsFor(state)
    val fills = List(slots.size) { slot ->
        key(slot) {
            animateFloatAsState(
                targetValue = if (slots[slot] in (state?.held ?: emptySet())) 1f else 0f,
                animationSpec = tween(INK_MILLIS, easing = FastOutSlowInEasing),
                label = "key",
            ).value
        }
    }
    val description = Messages.ring(state)

    Box(
        modifier = Modifier.size(side).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(side)) {
            drawRing(
                keys = slots.mapIndexed { slot, index -> Key(index == KeyShare.SEALED_INDEX, fills[slot]) },
                closed = closed,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (state == null) {
                Text(
                    "No cards yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "${state.familyHeld.coerceAtMost(state.needed)} of ${state.needed}",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    when {
                        state.complete -> "Ready to open"
                        state.sealedRequired && state.familyHeld >= state.needed -> "Sealed card needed"
                        else -> "cards needed"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** A small static ring with three keys, used as the app's mark. */
@Composable
fun RingMark(side: Dp = 40.dp) {
    Canvas(modifier = Modifier.size(side)) {
        drawRing(
            keys = List(3) { Key(sealed = false, fill = 1f) },
            closed = 1f,
            keyFraction = 0.16f,
            ringFraction = 0.08f,
        )
    }
}

/** The card index shown at each slot, family cards first, seal last. */
private fun slotsFor(state: RingState?): List<Int> {
    if (state == null) return emptyList()
    val family = (1..state.cardCount).toList()
    return if (state.sealedRequired) family + KeyShare.SEALED_INDEX else family
}

/** One key on the ring and how far it has filled, from 0 to 1. */
private class Key(val sealed: Boolean, val fill: Float)

private fun DrawScope.drawRing(
    keys: List<Key>,
    closed: Float,
    keyFraction: Float = 0.068f,
    ringFraction: Float = 0.036f,
) {
    // Sizes are fractions of the canvas so the same drawing works as a
    // large progress ring and as a small mark.
    val keySize = size.minDimension * keyFraction
    val ringWidth = size.minDimension * ringFraction
    val radius = size.minDimension / 2 - keySize * 2.2f
    val ringBox = Size(radius * 2, radius * 2)
    val ringTopLeft = Offset(center.x - radius, center.y - radius)

    // The bare ring, then brass running around it as it closes, then a
    // soft glow that swells and fades as the brass completes the circle.
    drawCircle(color = KinringColors.Line, radius = radius, style = Stroke(width = ringWidth))
    if (closed > 0f) {
        drawArc(
            color = KinringColors.Brass,
            startAngle = -90f,
            sweepAngle = 360f * closed,
            useCenter = false,
            topLeft = ringTopLeft,
            size = ringBox,
            style = Stroke(width = ringWidth, cap = StrokeCap.Round),
        )
        val glow = swell(closed)
        if (glow > 0.01f) {
            drawCircle(
                color = KinringColors.Brass.copy(alpha = 0.16f * glow),
                radius = radius,
                style = Stroke(width = ringWidth * (1f + 2.5f * glow)),
            )
        }
    }

    for ((slot, key) in keys.withIndex()) {
        // Start at the top and go clockwise.
        val angle = -PI / 2 + 2 * PI * slot / keys.size
        val centre = Offset(
            x = center.x + radius * cos(angle).toFloat(),
            y = center.y + radius * sin(angle).toFloat(),
        )
        val ink = if (key.sealed) KinringColors.Moss else KinringColors.Brass
        drawInk(centre, keySize, ink, key.fill, angle)
        if (key.sealed) drawSeal(centre, keySize, key.fill) else drawKeyBow(centre, keySize, key.fill)
    }
}

/** Rises from 0 to 1 and back to 0 as [t] goes from 0 to 1. */
private fun swell(t: Float): Float = sin(PI * t).toFloat()

/**
 * Ink spreading from a key while it fills: two soft blots that grow and
 * fade, the second drifting outward so the edge is not a perfect circle.
 */
private fun DrawScope.drawInk(centre: Offset, keySize: Float, ink: Color, fill: Float, angle: Double) {
    val strength = swell(fill)
    if (strength < 0.01f) return
    val blots = listOf(0f to 1f, 0.55f to 0.7f)
    for ((drift, scale) in blots) {
        val reach = keySize * (1.1f + 3.2f * fill) * scale
        val at = Offset(
            x = centre.x + keySize * drift * fill * cos(angle).toFloat(),
            y = centre.y + keySize * drift * fill * sin(angle).toFloat(),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ink.copy(alpha = 0.42f * strength), ink.copy(alpha = 0.16f * strength), Color.Transparent),
                center = at,
                radius = reach,
            ),
            radius = reach,
            center = at,
        )
    }
}

/** The round head of a key, with the hole a ring passes through. */
private fun DrawScope.drawKeyBow(centre: Offset, radius: Float, fill: Float) {
    drawCircle(color = lerp(KinringColors.Paper, KinringColors.Brass, fill), radius = radius, center = centre)
    if (fill < 1f) {
        drawCircle(
            color = KinringColors.Line.copy(alpha = 1f - fill),
            radius = radius,
            center = centre,
            style = Stroke(width = radius * 0.18f),
        )
    }
    drawCircle(
        color = lerp(KinringColors.Line, KinringColors.Paper, fill),
        radius = radius * 0.34f,
        center = centre,
    )
}

/** The sealed card: a square seal rather than a key. */
private fun DrawScope.drawSeal(centre: Offset, radius: Float, fill: Float) {
    val side = radius * 1.8f
    val topLeft = Offset(centre.x - side / 2, centre.y - side / 2)
    val corner = CornerRadius(radius * 0.35f)
    drawRoundRect(
        color = lerp(KinringColors.Paper, KinringColors.Moss, fill),
        topLeft = topLeft,
        size = Size(side, side),
        cornerRadius = corner,
    )
    if (fill < 1f) {
        drawRoundRect(
            color = KinringColors.Line.copy(alpha = 1f - fill),
            topLeft = topLeft,
            size = Size(side, side),
            cornerRadius = corner,
            style = Stroke(width = radius * 0.18f),
        )
    }
}
