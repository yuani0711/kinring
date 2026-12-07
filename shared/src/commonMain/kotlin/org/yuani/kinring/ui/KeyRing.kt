package org.yuani.kinring.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import org.yuani.kinring.flow.Gathered
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.ui.theme.KinringColors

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
 * clockwise in card order; the sealed card is a wax seal after the last
 * key. When a card arrives its key fills with brass that spreads
 * outward and fades, like ink on paper. When enough cards are in, brass
 * runs once around the ring and the ring closes.
 */
@Composable
fun KeyRing(state: RingState?, side: Dp = 240.dp, title: String? = null, subtitle: String? = null) {
    val closed by animateFloatAsState(
        targetValue = if (state?.complete == true) 1f else 0f,
        animationSpec = tween(CLOSE_MILLIS, easing = FastOutSlowInEasing),
        label = "ring",
    )
    // The number of keys glides rather than jumps: a key added slides out
    // from the top and grows, the others move along the ring to make room,
    // like beads threaded onto a string; a key removed shrinks back.
    val beads = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    val family by animateFloatAsState((state?.cardCount ?: 0).toFloat(), beads, label = "family")
    val seal by animateFloatAsState(if (state?.sealedRequired == true) 1f else 0f, beads, label = "seal")
    val held = state?.held ?: emptySet()
    val limit = maxOf(MIN_SLOTS, state?.cardCount ?: 0)
    val sealFill = inkFill(KeyShare.SEALED_INDEX in held)
    val familyFills = List(limit) { slot ->
        key(slot) { inkFill(slot + 1 in held) }
    }
    val keys = buildList {
        for (slot in 0 until minOf(ceil(family).toInt(), limit)) {
            val scale = (family - slot).coerceIn(0f, 1f)
            if (scale > 0.01f) add(Key(sealed = false, fill = familyFills[slot], position = slot.toFloat(), scale = scale))
        }
        if (seal > 0.01f) add(Key(sealed = true, fill = sealFill, position = family, scale = seal))
    }
    val rest by animateFloatAsState(
        targetValue = if (state?.complete == true) 1f else 0f,
        animationSpec = tween(CLOSE_MILLIS),
        label = "rest",
    )
    val compact = side < 200.dp
    val description = Messages.ring(state)

    Box(
        modifier = Modifier.size(side).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(side)) {
            drawRing(keys = keys, total = family + seal, closed = closed, rest = rest)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (state == null) {
                Text(
                    "No cards yet",
                    style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "${state.familyHeld.coerceAtMost(state.needed)} of ${state.needed}",
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                )
                // A small ring has room for the count only.
                if (!compact) {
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
}

/**
 * The app's mark, as in the logo: five keys and the sealed card on a
 * closed ring, three keys lit, two not needed, the moment a kit opens.
 */
@Composable
fun RingMark(side: Dp = 48.dp) {
    Canvas(modifier = Modifier.size(side)) {
        drawRing(
            keys = List(5) { Key(sealed = false, fill = if (it % 2 == 0) 1f else 0f, position = it.toFloat()) } +
                Key(sealed = true, fill = 1f, position = 5f),
            total = 6f,
            closed = 1f,
            keyFraction = 0.085f,
            ringFraction = 0.05f,
        )
    }
}

/** Keys drawn ahead of time, so the first changes of the counter animate too. */
private const val MIN_SLOTS = 10

/**
 * How full a key is, from 0 to 1, moving towards [held]. An Animatable
 * that starts empty, rather than animate*AsState, which would start at its
 * first target: the first card would then appear already filled, with no ink.
 */
@Composable
private fun inkFill(held: Boolean): Float {
    val fill = remember { Animatable(0f) }
    val target = if (held) 1f else 0f
    LaunchedEffect(target) { fill.animateTo(target, tween(INK_MILLIS, easing = FastOutSlowInEasing)) }
    return fill.value
}

/**
 * One key on the ring.
 *
 * @property fill how far it has filled with ink, from 0 to 1.
 * @property position where it sits, counted in key spacings from the top;
 *   fractional while keys are being added or removed.
 * @property scale its size, from 0 to 1, while it appears or disappears.
 */
private class Key(val sealed: Boolean, val fill: Float, val position: Float, val scale: Float = 1f)

private fun DrawScope.drawRing(
    keys: List<Key>,
    total: Float,
    closed: Float,
    rest: Float = 0f,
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

    if (total <= 0f) return
    for (key in keys) {
        // Start at the top and go clockwise.
        val angle = -PI / 2 + 2 * PI * key.position / total
        val centre = Offset(
            x = center.x + radius * cos(angle).toFloat(),
            y = center.y + radius * sin(angle).toFloat(),
        )
        val ink = if (key.sealed) KinringColors.Wax else KinringColors.Brass
        drawInk(centre, keySize * key.scale, ink, key.fill, angle)
        // Once the ring is closed, keys that were not needed step back:
        // their holders still matter, but nothing is missing.
        val quiet = rest * (1f - key.fill)
        val bowSize = keySize * key.scale * (1f - 0.3f * quiet)
        val alpha = 1f - 0.55f * quiet
        if (key.sealed) drawWaxSeal(centre, bowSize * 1.15f, key.fill, alpha) else drawKeyBow(centre, bowSize, key.fill, alpha)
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
private fun DrawScope.drawKeyBow(centre: Offset, radius: Float, fill: Float, alpha: Float) {
    drawCircle(color = lerp(KinringColors.Paper, KinringColors.Brass, fill), radius = radius, center = centre, alpha = alpha)
    if (fill < 1f) {
        drawCircle(
            color = KinringColors.Line,
            radius = radius,
            center = centre,
            style = Stroke(width = radius * 0.18f),
            alpha = alpha * (1f - fill),
        )
    }
    drawCircle(
        color = lerp(KinringColors.Line, KinringColors.Paper, fill),
        radius = radius * 0.34f,
        center = centre,
        alpha = alpha,
    )
}

/**
 * A wax seal on its own, for the sealed card and its switch.
 */
@Composable
fun WaxSeal(side: Dp = 40.dp) {
    Canvas(modifier = Modifier.size(side)) {
        drawWaxSeal(center, size.minDimension * 0.42f, fill = 1f, alpha = 1f)
    }
}

/**
 * The sealed card as a wax seal: an uneven blob of copper wax, a
 * pressed disc in the middle with a sprig of leaves, and a glint on the
 * rim. Round like the keys so it sits on the ring naturally, but nothing
 * like them in texture. An envelope was considered and rejected: it reads
 * as email, which a kit also contains.
 *
 * With [fill] at 0 the seal is drawn as an outline on paper, the way an
 * empty key is.
 */
internal fun DrawScope.drawWaxSeal(centre: Offset, radius: Float, fill: Float, alpha: Float) {
    val wax = lerp(KinringColors.Paper, KinringColors.Wax, fill)
    val engraving = lerp(KinringColors.Line, KinringColors.WaxPale, fill)
    val edge = waxEdge(centre, radius)

    if (fill > 0f) {
        // A soft shadow under the wax, slightly down and to the right.
        drawPath(
            waxEdge(Offset(centre.x + radius * 0.04f, centre.y + radius * 0.08f), radius),
            color = Color.Black,
            alpha = 0.16f * fill * alpha,
        )
    }
    drawPath(edge, color = wax, alpha = alpha)
    if (fill < 1f) {
        drawPath(edge, color = KinringColors.Line, style = Stroke(width = radius * 0.1f), alpha = alpha * (1f - fill))
    }

    // The pressed disc, a little lighter than the wax, with a groove round it.
    val disc = radius * 0.7f
    drawCircle(color = lerp(wax, Color.White, 0.1f * fill), radius = disc, center = centre, alpha = alpha)
    drawCircle(
        color = lerp(KinringColors.Line, lerp(KinringColors.Wax, KinringColors.WaxDeep, 0.55f), fill),
        radius = disc,
        center = centre,
        style = Stroke(width = radius * 0.06f),
        alpha = alpha,
    )

    // A glint on the upper left of the rim.
    val glint = radius * 0.86f
    drawArc(
        color = Color.White,
        startAngle = 200f,
        sweepAngle = 50f,
        useCenter = false,
        topLeft = Offset(centre.x - glint, centre.y - glint),
        size = Size(glint * 2, glint * 2),
        style = Stroke(width = radius * 0.07f, cap = StrokeCap.Round),
        alpha = 0.35f * fill * alpha,
    )

    drawSprig(centre, radius, engraving, lerp(wax, engraving, 0.25f), alpha)
}

/** An uneven wax outline: a circle disturbed by three gentle waves. */
private fun waxEdge(centre: Offset, radius: Float): Path {
    val path = Path()
    val steps = 120
    for (step in 0..steps) {
        val theta = 2 * PI * step / steps
        val wobble = 0.055 * sin(3 * theta + 0.4) + 0.035 * sin(5 * theta + 1.3) + 0.02 * sin(9 * theta + 2.1)
        val r = radius * (1 + wobble).toFloat()
        val x = centre.x + r * cos(theta).toFloat()
        val y = centre.y + r * sin(theta).toFloat()
        if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * A sprig of leaves pressed into the wax: a curved stem rising to the
 * upper right, leaves alternating on either side, and a bud at the tip.
 */
private fun DrawScope.drawSprig(centre: Offset, radius: Float, line: Color, leafFill: Color, alpha: Float) {
    val width = radius * 0.035f
    val start = Offset(centre.x - radius * 0.32f, centre.y + radius * 0.42f)
    val bend = Offset(centre.x - radius * 0.02f, centre.y + radius * 0.05f)
    val tip = Offset(centre.x + radius * 0.22f, centre.y - radius * 0.45f)
    fun along(t: Float): Offset = quadratic(start, bend, tip, t)

    val stem = Path()
    stem.moveTo(start.x, start.y)
    for (step in 1..24) along(step / 24f).let { stem.lineTo(it.x, it.y) }
    drawPath(stem, color = line, style = Stroke(width = width, cap = StrokeCap.Round), alpha = alpha)

    val leaves = listOf(0.25f to 1, 0.4f to -1, 0.55f to 1, 0.7f to -1, 0.85f to 1)
    val lengths = listOf(0.30f, 0.32f, 0.30f, 0.27f, 0.22f)
    for ((index, leaf) in leaves.withIndex()) {
        val (t, side) = leaf
        val base = along(t)
        val ahead = along(t + 0.03f)
        val heading = atan2(ahead.y - base.y, ahead.x - base.x) + side * (if (side > 0) 0.8f else 1.0f)
        drawLeaf(base, heading, radius * lengths[index], line, leafFill, width, alpha)
    }
    val beforeTip = along(0.95f)
    drawLeaf(tip, atan2(tip.y - beforeTip.y, tip.x - beforeTip.x), radius * 0.2f, line, leafFill, width, alpha)
}

/** One leaf: two curves meeting at a point, with a vein down the middle. */
private fun DrawScope.drawLeaf(
    base: Offset,
    heading: Float,
    length: Float,
    line: Color,
    fill: Color,
    width: Float,
    alpha: Float,
) {
    val tip = Offset(base.x + length * cos(heading), base.y + length * sin(heading))
    val middle = Offset((base.x + tip.x) / 2, (base.y + tip.y) / 2)
    val spread = length * 0.32f
    val normal = Offset(-sin(heading), cos(heading))
    val path = Path()
    path.moveTo(base.x, base.y)
    for (side in listOf(1f, -1f)) {
        val control = Offset(middle.x + normal.x * spread * side, middle.y + normal.y * spread * side)
        val from = if (side > 0) base else tip
        val to = if (side > 0) tip else base
        for (step in 1..12) quadratic(from, control, to, step / 12f).let { path.lineTo(it.x, it.y) }
    }
    path.close()
    drawPath(path, color = fill, alpha = alpha)
    drawPath(path, color = line, style = Stroke(width = width), alpha = alpha)
    val veinEnd = Offset(base.x + 0.8f * length * cos(heading), base.y + 0.8f * length * sin(heading))
    drawLine(color = line, start = base, end = veinEnd, strokeWidth = width / 2, alpha = alpha)
}

/** A point on the quadratic curve from [from] through [control] to [to]. */
private fun quadratic(from: Offset, control: Offset, to: Offset, t: Float): Offset {
    val u = 1 - t
    return Offset(
        x = u * u * from.x + 2 * u * t * control.x + t * t * to.x,
        y = u * u * from.y + 2 * u * t * control.y + t * t * to.y,
    )
}
