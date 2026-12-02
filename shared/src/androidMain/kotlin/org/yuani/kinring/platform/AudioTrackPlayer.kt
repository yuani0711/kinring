package org.yuani.kinring.platform

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * The Android speaker. The whole message is handed to an [AudioTrack] in
 * static mode, and a marker at the last sample reports the end. Playing
 * needs no permission; recording, which does, is not wired up on Android
 * yet.
 */
internal class AudioTrackPlayer : VoicePlayer {
    private var track: AudioTrack? = null

    override fun play(samples: ShortArray, sampleRate: Int, onFinished: () -> Unit) {
        stop()
        if (samples.isEmpty()) {
            onFinished()
            return
        }
        val created = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
        } catch (unsupported: UnsupportedOperationException) {
            onFinished()
            return
        } catch (invalid: IllegalArgumentException) {
            onFinished()
            return
        }
        created.write(samples, 0, samples.size)
        created.notificationMarkerPosition = samples.size
        created.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(finished: AudioTrack) {
                if (track === finished) {
                    stop()
                    onFinished()
                }
            }

            override fun onPeriodicNotification(playing: AudioTrack) = Unit
        })
        track = created
        created.play()
    }

    override fun stop() {
        val playing = track ?: return
        track = null
        try {
            playing.stop()
        } catch (notPlaying: IllegalStateException) {
            // Already stopped; releasing is all that is left.
        }
        playing.release()
    }
}
