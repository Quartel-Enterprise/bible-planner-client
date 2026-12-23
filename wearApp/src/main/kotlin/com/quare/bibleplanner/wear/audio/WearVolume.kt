package com.quare.bibleplanner.wear.audio

import android.media.AudioManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

// Why: the crown sends many small turns, so they add up until they are worth one step of the system's volume.
internal class WearVolume(
    private val audioManager: AudioManager,
) {
    var level by mutableFloatStateOf(readLevel())
        private set

    private var pendingPixels = 0f

    fun turn(pixels: Float) {
        pendingPixels += pixels
        val steps = (pendingPixels / PIXELS_PER_STEP).toInt()
        if (steps == 0) return
        pendingPixels -= steps * PIXELS_PER_STEP
        val direction = if (steps > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        repeat(abs(steps)) {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        }
        level = readLevel()
    }

    private fun readLevel(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    private companion object {
        const val PIXELS_PER_STEP = 48f
    }
}
