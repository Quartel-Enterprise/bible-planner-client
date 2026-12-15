package com.quare.bibleplanner.core.chapterlistening.domain.model

import kotlin.math.roundToInt

// Why: the episode watch page picks any 0.05 step in this range, so every saved or requested speed lands on one.
object ListeningSpeed {
    const val MIN: Float = 0.25f
    const val MAX: Float = 2f
    const val STEP: Float = 0.05f
    private const val STEPS_PER_UNIT = 20

    fun normalize(speed: Float): Float {
        if (speed.isNaN()) return ChapterListeningSettingsModel.DEFAULT_SPEED
        val steps = (speed.coerceIn(MIN, MAX) * STEPS_PER_UNIT).roundToInt()
        return steps / STEPS_PER_UNIT.toFloat()
    }

    fun slowerOrNull(speed: Float): Float? = stepOrNull(
        speed = speed,
        steps = -1,
    )

    fun fasterOrNull(speed: Float): Float? = stepOrNull(
        speed = speed,
        steps = 1,
    )

    private fun stepOrNull(
        speed: Float,
        steps: Int,
    ): Float? {
        val current = normalize(speed)
        return normalize(current + steps * STEP).takeIf { it != current }
    }
}
