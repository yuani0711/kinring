package org.yuani.kinring.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import org.yuani.kinring.platform.VoicePlayer
import org.yuani.kinring.platform.VoiceRecorder
import org.yuani.kinring.ui.theme.KinringColors
import org.yuani.kinring.voice.VoiceNote

/** Bars in a recorded message's waveform. */
private const val BARS = 56

/** Bars in the live waveform while recording, a tenth of a second each. */
private const val LIVE_BARS = 48

/** Below this level throughout, a recording is silence. */
private const val SILENCE = 64

/** Recordings shorter than this are treated as a slip of the finger. */
private const val SHORTEST_SECONDS = 0.5

/**
 * Recording a voice message while preparing a kit. One tile changes with
 * the state: an invitation to record, then a live waveform while
 * recording, then the recording itself with play, record again and remove.
 * Where the platform has no recorder yet, an existing message can still be
 * played.
 *
 * Nothing on the Create tab is marked optional, because everything is:
 * a kit needs only one thing written or said.
 */
@Composable
fun VoiceRecorderPanel(
    recorder: VoiceRecorder?,
    player: VoicePlayer?,
    voice: VoiceNote?,
    onVoice: (VoiceNote?) -> Unit,
) {
    var recording by remember { mutableStateOf(false) }
    var elapsed by remember { mutableStateOf(0.0) }
    var levels by remember { mutableStateOf(emptyList<Float>()) }
    var problem by remember { mutableStateOf<String?>(null) }

    fun begin() {
        problem = null
        levels = emptyList()
        elapsed = 0.0
        recording = recorder?.start() == true
        if (!recording) problem = Messages.NO_MICROPHONE
    }

    fun finish() {
        val samples = recorder?.stop() ?: ShortArray(0)
        recording = false
        if (samples.size < VoiceNote.SAMPLE_RATE * SHORTEST_SECONDS) {
            problem = "That was too short to keep. Press record and speak, then press stop."
        } else if (samples.all { abs(it.toInt()) < SILENCE }) {
            // What a refused microphone permission sounds like on macOS.
            problem = "Only silence was recorded. Check that Kinring may use the microphone: on a Mac, " +
                "System Settings, Privacy & Security, Microphone."
        } else {
            onVoice(VoiceNote.of(samples))
        }
    }

    LaunchedEffect(recording) {
        if (!recording) return@LaunchedEffect
        val started = TimeSource.Monotonic.markNow()
        while (recording) {
            elapsed = started.elapsedNow().inWholeMilliseconds / 1000.0
            levels = (levels + (recorder?.level ?: 0f)).takeLast(LIVE_BARS)
            if (elapsed >= VoiceNote.MAX_SECONDS) finish()
            delay(100)
        }
    }
    // Never leave the microphone open behind a screen that has gone.
    DisposableEffect(recorder) { onDispose { if (recording) recorder?.stop() } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("A voice message", style = MaterialTheme.typography.titleSmall)
        when {
            recording -> Tile {
                RoundButton(KinringColors.Alarm, "Stop recording", onClick = { finish() }) { StopGlyph() }
                LiveWave(levels, Modifier.weight(1f))
                Text(
                    "${clock(elapsed)} / ${clock(VoiceNote.MAX_SECONDS.toDouble())}",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            voice != null -> VoicePlayback(
                voice = voice,
                player = player,
                onRedo = if (recorder != null) ({ begin() }) else null,
                onRemove = { onVoice(null) },
            )
            recorder != null -> Tile(onClick = { begin() }) {
                RoundButton(KinringColors.Alarm.copy(alpha = 0.12f), "Record a voice message", onClick = { begin() }) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(KinringColors.Alarm))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Record in your own voice", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Up to ten minutes. Some people say thank you, sorry, I love you, and goodbye.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> Text(
                "Recording works in the desktop app for now.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        problem?.let { ErrorText(it) }
    }
}

/**
 * A voice message to play: a round play button, the waveform filling with
 * brass as it plays and the time; while preparing a kit, also record again
 * and remove. A plain panel like the text fields, so the brass of the
 * waveform is the only colour.
 */
@Composable
fun VoicePlayback(
    voice: VoiceNote,
    player: VoicePlayer?,
    onRedo: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val peaks = remember(voice) { voice.peaks(BARS) }
    var playing by remember(voice) { mutableStateOf(false) }
    var progress by remember(voice) { mutableStateOf(0f) }

    LaunchedEffect(playing) {
        if (!playing) {
            progress = 0f
            return@LaunchedEffect
        }
        val started = TimeSource.Monotonic.markNow()
        while (playing) {
            withFrameMillis { }
            val seconds = started.elapsedNow().inWholeMilliseconds / 1000.0
            progress = (seconds / voice.durationSeconds).toFloat().coerceAtMost(1f)
        }
    }
    DisposableEffect(voice) { onDispose { player?.stop() } }

    Tile {
        RoundButton(
            colour = if (player != null) KinringColors.Moss else KinringColors.Line,
            label = if (playing) "Stop the voice message" else "Play the voice message",
            onClick = {
                if (player == null) return@RoundButton
                if (playing) {
                    player.stop()
                    playing = false
                } else {
                    playing = true
                    player.play(voice.samples(), voice.sampleRate) { playing = false }
                }
            },
        ) { if (playing) StopGlyph() else PlayGlyph() }
        Canvas(modifier = Modifier.weight(1f).height(40.dp)) {
            val slot = size.width / peaks.size
            val bar = slot * 0.55f
            for ((index, peak) in peaks.withIndex()) {
                val height = maxOf(size.height * peak, 3.dp.toPx())
                val played = (index + 0.5f) / peaks.size <= progress
                drawRoundRect(
                    color = if (played) KinringColors.Brass else KinringColors.InkSoft.copy(alpha = 0.3f),
                    topLeft = Offset(index * slot + (slot - bar) / 2, (size.height - height) / 2),
                    size = Size(bar, height),
                    cornerRadius = CornerRadius(bar / 2),
                )
            }
        }
        Text(
            clock(if (playing) voice.durationSeconds * progress else voice.durationSeconds),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.width(44.dp),
        )
        if (onRedo != null) IconSpot("Record again", onRedo) { RedoGlyph() }
        if (onRemove != null) IconSpot("Remove the voice message", onRemove) { BinGlyph() }
    }
}

/**
 * The panel every voice state sits in: an outline with no fill, exactly
 * like the text fields above it, so the voice reads as one more field.
 */
@Composable
private fun Tile(onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/** The microphone's loudness over the last few seconds, newest on the right. */
@Composable
private fun LiveWave(levels: List<Float>, modifier: Modifier) {
    Canvas(modifier = modifier.height(40.dp)) {
        val slot = size.width / LIVE_BARS
        val bar = slot * 0.55f
        val offset = LIVE_BARS - levels.size
        for ((index, level) in levels.withIndex()) {
            // Speech rarely nears full scale; lift quiet levels so the bars move.
            val height = maxOf(size.height * minOf(1f, sqrt(level) * 1.4f), 3.dp.toPx())
            drawRoundRect(
                color = KinringColors.Alarm.copy(alpha = 0.75f),
                topLeft = Offset((offset + index) * slot + (slot - bar) / 2, (size.height - height) / 2),
                size = Size(bar, height),
                cornerRadius = CornerRadius(bar / 2),
            )
        }
    }
}

/** A large round button with a glyph, for play, record and stop. */
@Composable
private fun RoundButton(colour: Color, label: String, onClick: () -> Unit, glyph: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colour)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { glyph() }
}

/** A small round target for an icon, 40 dp, labelled for screen readers. */
@Composable
private fun IconSpot(label: String, onClick: () -> Unit, glyph: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { glyph() }
}

@Composable
private fun PlayGlyph() {
    Canvas(modifier = Modifier.size(16.dp)) {
        val triangle = Path().apply {
            moveTo(size.width * 0.2f, 0f)
            lineTo(size.width, size.height / 2)
            lineTo(size.width * 0.2f, size.height)
            close()
        }
        drawPath(triangle, color = KinringColors.Paper)
    }
}

@Composable
private fun StopGlyph() {
    Canvas(modifier = Modifier.size(14.dp)) {
        drawRoundRect(color = KinringColors.Paper, cornerRadius = CornerRadius(size.width * 0.15f))
    }
}

/** A bin, drawn rather than taken from an icon set. */
@Composable
private fun BinGlyph() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val ink = KinringColors.InkSoft
        val line = 1.8.dp.toPx()
        val w = size.width
        val h = size.height
        drawLine(ink, Offset(w * 0.08f, h * 0.22f), Offset(w * 0.92f, h * 0.22f), line, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.38f, h * 0.08f), Offset(w * 0.62f, h * 0.08f), line, StrokeCap.Round)
        val body = Path().apply {
            moveTo(w * 0.18f, h * 0.3f)
            lineTo(w * 0.25f, h * 0.95f)
            lineTo(w * 0.75f, h * 0.95f)
            lineTo(w * 0.82f, h * 0.3f)
        }
        drawPath(body, ink, style = Stroke(width = line, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(ink, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.44f, h * 0.82f), line, StrokeCap.Round)
        drawLine(ink, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.56f, h * 0.82f), line, StrokeCap.Round)
    }
}

/**
 * A circular arrow, for recording again: a thin, nearly closed circle with
 * a small solid arrowhead at its upper right, the shape people know from
 * "reload".
 */
@Composable
private fun RedoGlyph() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val ink = KinringColors.InkSoft
        val width = size.width * 0.065f
        val radius = size.width * (0.5f - 0.1f) - width / 2
        val startAngle = 343f
        val sweepAngle = 329f
        drawArc(
            color = ink,
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = width, cap = StrokeCap.Round),
        )
        // A small solid triangle where the circle ends, pointing along it.
        val end = (startAngle + sweepAngle) * PI / 180
        val along = Offset(-sin(end).toFloat(), cos(end).toFloat())
        val outward = Offset(cos(end).toFloat(), sin(end).toFloat())
        val at = Offset(center.x + radius * outward.x, center.y + radius * outward.y)
        val head = Path().apply {
            moveTo(
                at.x + outward.x * width * 1.55f - along.x * width * 0.2f,
                at.y + outward.y * width * 1.55f - along.y * width * 0.2f,
            )
            lineTo(at.x + along.x * width * 2.3f, at.y + along.y * width * 2.3f)
            lineTo(
                at.x - outward.x * width * 1.55f - along.x * width * 0.2f,
                at.y - outward.y * width * 1.55f - along.y * width * 0.2f,
            )
            close()
        }
        drawPath(head, ink)
    }
}

/** Seconds as m:ss. */
private fun clock(seconds: Double): String {
    val whole = seconds.toInt().coerceAtLeast(0)
    return "${whole / 60}:${(whole % 60).toString().padStart(2, '0')}"
}
