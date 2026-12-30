package com.quare.bibleplanner.wear.audio

import android.media.AudioManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

// Why: the crown sends many small turns, so they add up until they are worth one step of the system's volume.
internal class WearVolume(
    private val audioManager: AudioManager,
) {
    val lastStep: Int = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    var step by mutableIntStateOf(readStep())
        private set

    val level: Float
        get() = step.toFloat() / lastStep

    private var pendingPixels = 0f

    fun turn(
        pixels: Float,
        onLimitReached: () -> Unit,
    ) {
        pendingPixels += pixels
        val steps = (pendingPixels / PIXELS_PER_STEP).toInt()
        if (steps == 0) return
        pendingPixels -= steps * PIXELS_PER_STEP
        val direction = if (steps > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        // Why: read again, since the headphones may have moved it away from a limit after the last turn.
        val previousStep = readStep()
        repeat(abs(steps)) { adjust(direction) }
        refresh()
        if (step != previousStep && (step == 0 || step == lastStep)) onLimitReached()
    }

    fun raise() {
        adjust(AudioManager.ADJUST_RAISE)
        refresh()
    }

    fun lower() {
        adjust(AudioManager.ADJUST_LOWER)
        refresh()
    }

    // Why: the headphones and the system's own controls change the volume too.
    fun refresh() {
        step = readStep()
    }

    private fun adjust(direction: Int) {
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
    }

    private fun readStep(): Int = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

    private companion object {
        const val PIXELS_PER_STEP = 48f
    }
}
