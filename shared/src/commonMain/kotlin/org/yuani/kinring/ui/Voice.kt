package org.yuani.kinring.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import org.yuani.kinring.platform.VoicePlayer
import org.yuani.kinring.platform.VoiceRecorder
import org.yuani.kinring.ui.theme.KinringColors
import org.yuani.kinring.voice.VoiceNote

/** Bars in a waveform. */
private const val BARS = 56

/** Below this level throughout, a recording is silence. */
private const val SILENCE = 64

/** Recordings shorter than this are treated as a slip of the finger. */
private const val SHORTEST_SECONDS = 0.5

/**
 * Recording a voice message while preparing a kit: record, listen back,
 * record again or remove. Where the platform has no recorder yet, an
 * existing message can still be played.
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
    var level by remember { mutableStateOf(0f) }
    var problem by remember { mutableStateOf<String?>(null) }

    fun finish() {
        val samples = recorder?.stop() ?: ShortArray(0)
        recording = false
        if (samples.size < VoiceNote.SAMPLE_RATE * SHORTEST_SECONDS) {
            problem = "That was too short to keep. Press Record and speak, then press Stop."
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
            level = recorder?.level ?: 0f
            if (elapsed >= VoiceNote.MAX_SECONDS) finish()
            delay(100)
        }
    }
    // Never leave the microphone open behind a screen that has gone.
    DisposableEffect(recorder) { onDispose { if (recording) recorder?.stop() } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("A voice message", style = MaterialTheme.typography.titleSmall)
        Text(
            "Optional. Up to a minute in your own voice, played to your family when they open the kit.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when {
            recording -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RecordingDot()
                Text(
                    "${clock(elapsed)} of ${clock(VoiceNote.MAX_SECONDS.toDouble())}",
                    style = MaterialTheme.typography.titleSmall,
                )
                LevelMeter(level, Modifier.weight(1f))
                Button(onClick = { finish() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Stop", style = MaterialTheme.typography.labelLarge)
                }
            }
            voice != null -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VoicePlayback(voice, player, onRemove = { onVoice(null) })
                if (recorder != null) {
                    TextButton(onClick = {
                        problem = null
                        recording = recorder.start()
                        if (!recording) problem = Messages.NO_MICROPHONE
                    }) { Text("Record again", style = MaterialTheme.typography.labelLarge) }
                }
            }
            recorder != null -> OutlinedButton(
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    problem = null
                    recording = recorder.start()
                    if (!recording) problem = Messages.NO_MICROPHONE
                },
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(KinringColors.Alarm))
                Text("  Record a voice message", style = MaterialTheme.typography.labelLarge)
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
 * brass as it plays, the time, and, while preparing a kit, a bin to
 * remove it. A plain panel like the other fields, so the brass of the
 * waveform is the only colour.
 */
@Composable
fun VoicePlayback(voice: VoiceNote, player: VoicePlayer?, onRemove: (() -> Unit)? = null) {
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PlayButton(playing = playing, enabled = player != null) {
            if (player == null) return@PlayButton
            if (playing) {
                player.stop()
                playing = false
            } else {
                playing = true
                player.play(voice.samples(), voice.sampleRate) { playing = false }
            }
        }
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
        if (onRemove != null) BinButton(onRemove)
    }
}

/** A small bin, drawn rather than taken from an icon set. */
@Composable
private fun BinButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Remove the voice message" },
        contentAlignment = Alignment.Center,
    ) {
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
}

@Composable
private fun PlayButton(playing: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val label = if (playing) "Stop the voice message" else "Play the voice message"
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) KinringColors.Moss else KinringColors.Line)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            if (playing) {
                drawRoundRect(
                    color = KinringColors.Paper,
                    topLeft = Offset(size.width * 0.1f, size.height * 0.1f),
                    size = Size(size.width * 0.8f, size.height * 0.8f),
                    cornerRadius = CornerRadius(size.width * 0.12f),
                )
            } else {
                val triangle = Path().apply {
                    moveTo(size.width * 0.2f, 0f)
                    lineTo(size.width, size.height / 2)
                    lineTo(size.width * 0.2f, size.height)
                    close()
                }
                drawPath(triangle, color = KinringColors.Paper)
            }
        }
    }
}

/** A red dot that breathes while the microphone is on. */
@Composable
private fun RecordingDot() {
    val breath by rememberInfiniteTransition(label = "recording").animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "dot",
    )
    Box(Modifier.size(14.dp).alpha(breath).clip(CircleShape).background(KinringColors.Alarm))
}

/** A thin bar showing how loud the microphone hears the speaker. */
@Composable
private fun LevelMeter(level: Float, modifier: Modifier) {
    Box(
        modifier = modifier
            .height(6.dp)
            .clip(CircleShape)
            .background(KinringColors.Line),
    ) {
        Box(
            Modifier
                .fillMaxWidth(level.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(CircleShape)
                .background(KinringColors.Moss),
        )
    }
}

/** Seconds as m:ss. */
private fun clock(seconds: Double): String {
    val whole = seconds.toInt().coerceAtLeast(0)
    return "${whole / 60}:${(whole % 60).toString().padStart(2, '0')}"
}
