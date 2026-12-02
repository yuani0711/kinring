package org.yuani.kinring.platform

/**
 * The microphone, as the shared code needs it: start, stop, and get
 * 16-bit mono samples at [org.yuani.kinring.voice.VoiceNote.SAMPLE_RATE].
 * Compression, storage and the waveform are all shared code.
 */
interface VoiceRecorder {
    /** Starts recording. Returns false if no microphone could be opened. */
    fun start(): Boolean

    /** Stops recording and returns everything recorded since [start]. */
    fun stop(): ShortArray

    /** How loud the input is right now, from 0 to 1, for a live meter. */
    val level: Float
}

/** The speaker: plays 16-bit mono samples. */
interface VoicePlayer {
    /**
     * Plays [samples], stopping anything already playing. [onFinished] is
     * called when playback ends on its own or fails, possibly from another
     * thread; it is not called after [stop].
     */
    fun play(samples: ShortArray, sampleRate: Int, onFinished: () -> Unit)

    fun stop()
}
