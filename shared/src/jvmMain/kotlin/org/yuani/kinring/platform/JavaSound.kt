package org.yuani.kinring.platform

import org.yuani.kinring.voice.VoiceNote
import java.io.ByteArrayOutputStream
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.SourceDataLine
import javax.sound.sampled.TargetDataLine
import kotlin.math.abs

/** 16-bit signed little-endian mono, the format both directions use. */
private fun pcmFormat(sampleRate: Int) = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)

/**
 * The desktop microphone through `javax.sound.sampled`, which ships with
 * the JDK. On macOS the system asks once for microphone access for the
 * app (or for the IDE when run from it); if it is refused the recording
 * is silent rather than failing.
 */
internal class JavaSoundRecorder : VoiceRecorder {
    private val recorded = ByteArrayOutputStream()
    private var line: TargetDataLine? = null
    private var reader: Thread? = null

    @Volatile
    override var level: Float = 0f
        private set

    override fun start(): Boolean {
        if (line != null) return true
        val format = pcmFormat(VoiceNote.SAMPLE_RATE)
        val opened = try {
            AudioSystem.getTargetDataLine(format).apply {
                open(format)
                start()
            }
        } catch (unavailable: LineUnavailableException) {
            return false
        } catch (noMicrophone: IllegalArgumentException) {
            return false
        } catch (denied: SecurityException) {
            return false
        }
        synchronized(recorded) { recorded.reset() }
        line = opened
        val limit = VoiceNote.SAMPLE_RATE * 2 * VoiceNote.MAX_SECONDS
        reader = Thread {
            val chunk = ByteArray(VoiceNote.SAMPLE_RATE / 10 * 2)
            while (opened.isOpen) {
                val count = opened.read(chunk, 0, chunk.size)
                if (count <= 0) break
                synchronized(recorded) {
                    if (recorded.size() < limit) recorded.write(chunk, 0, minOf(count, limit - recorded.size()))
                }
                level = loudness(chunk, count)
            }
        }.apply {
            isDaemon = true
            start()
        }
        return true
    }

    override fun stop(): ShortArray {
        val opened = line ?: return ShortArray(0)
        line = null
        opened.stop()
        opened.close()
        reader?.join(1_000)
        reader = null
        level = 0f
        val bytes = synchronized(recorded) { recorded.toByteArray().also { recorded.reset() } }
        return ShortArray(bytes.size / 2) { i ->
            ((bytes[2 * i].toInt() and 0xFF) or (bytes[2 * i + 1].toInt() shl 8)).toShort()
        }
    }

    private fun loudness(chunk: ByteArray, count: Int): Float {
        var peak = 0
        for (i in 0 until count / 2) {
            val sample = (chunk[2 * i].toInt() and 0xFF) or (chunk[2 * i + 1].toInt() shl 8)
            peak = maxOf(peak, abs(sample.toShort().toInt()))
        }
        return peak / Short.MAX_VALUE.toFloat()
    }
}

/** The desktop speaker through `javax.sound.sampled`. */
internal class JavaSoundPlayer : VoicePlayer {
    @Volatile
    private var current: SourceDataLine? = null

    override fun play(samples: ShortArray, sampleRate: Int, onFinished: () -> Unit) {
        stop()
        val format = pcmFormat(sampleRate)
        val line = try {
            AudioSystem.getSourceDataLine(format).apply {
                open(format)
                start()
            }
        } catch (unavailable: LineUnavailableException) {
            onFinished()
            return
        } catch (noSpeaker: IllegalArgumentException) {
            onFinished()
            return
        }
        current = line
        Thread {
            val bytes = ByteArray(samples.size * 2)
            for ((i, sample) in samples.withIndex()) {
                bytes[2 * i] = sample.toInt().toByte()
                bytes[2 * i + 1] = (sample.toInt() shr 8).toByte()
            }
            var offset = 0
            while (offset < bytes.size && current === line) {
                offset += line.write(bytes, offset, minOf(4_096, bytes.size - offset))
            }
            val finishedOnItsOwn = current === line
            if (finishedOnItsOwn) line.drain()
            line.close()
            if (finishedOnItsOwn) {
                current = null
                onFinished()
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    override fun stop() {
        val line = current ?: return
        current = null
        line.stop()
        line.flush()
    }
}
