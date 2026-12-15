package com.hcmus.campusnav.ui

import android.media.AudioManager
import android.media.ToneGenerator

/** One pair of short tones per ready session, even if results arrive without onEndOfSpeech. */
internal class RecordingCues {
    private var tone: ToneGenerator? = null
    private var recording = false

    fun start(): Boolean {
        if (recording) return false
        recording = true
        // A missing audio device must never prevent recognition or haptic feedback.
        runCatching {
            val player = tone ?: ToneGenerator(AudioManager.STREAM_MUSIC, 55).also { tone = it }
            player.startTone(ToneGenerator.TONE_PROP_BEEP, 85)
        }
        return true
    }

    fun stop() {
        if (!recording) return
        recording = false
        runCatching { tone?.startTone(ToneGenerator.TONE_PROP_ACK, 60) }
    }

    fun release() {
        recording = false
        tone?.release()
        tone = null
    }
}
