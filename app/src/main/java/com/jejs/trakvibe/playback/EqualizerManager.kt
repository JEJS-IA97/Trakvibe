package com.jejs.trakvibe.playback

import android.media.audiofx.Equalizer

object EqualizerManager {
    private var equalizer: Equalizer? = null
    private var sessionId: Int = 0

    fun init(audioSessionId: Int) {
        if (this.sessionId == audioSessionId && equalizer != null) return
        this.sessionId = audioSessionId
        try {
            equalizer?.release()
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = false
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setEnabled(enabled: Boolean) {
        equalizer?.enabled = enabled
    }

    fun isEnabled(): Boolean = equalizer?.enabled ?: false

    fun getNumberOfBands(): Short = equalizer?.numberOfBands ?: 5

    fun getBandLevelRange(): ShortArray = equalizer?.bandLevelRange ?: shortArrayOf(-1500, 1500)

    fun getBandFreq(band: Short): Int = (equalizer?.getCenterFreq(band) ?: 0) / 1000

    fun setBandLevel(band: Short, level: Short) {
        equalizer?.setBandLevel(band, level)
    }

    fun getBandLevel(band: Short): Short = equalizer?.getBandLevel(band) ?: 0

    fun usePreset(preset: Short) {
        try {
            equalizer?.usePreset(preset)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun release() {
        equalizer?.release()
        equalizer = null
    }
}