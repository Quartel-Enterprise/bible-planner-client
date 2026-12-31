package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import kotlin.math.sin

private const val STEPS = 20
private const val WAVE_HEIGHT = 0.014f
private const val WAVE_LENGTH = 100f / 15f
private const val WAVE_SHIFT = 11f

// Why: the color rises as water does, with a wave that runs along the edge as the share read grows.
internal fun Path.setColoredArea(
    size: Size,
    coloredShare: Float,
) {
    rewind()
    moveTo(
        x = 0f,
        y = size.height,
    )
    repeat(STEPS + 1) { step ->
        val across = step.toFloat() / STEPS
        val wave = sin(across * WAVE_LENGTH + coloredShare * WAVE_SHIFT) * WAVE_HEIGHT
        lineTo(
            x = size.width * across,
            y = size.height * (1f - coloredShare + wave),
        )
    }
    lineTo(
        x = size.width,
        y = size.height,
    )
    close()
}

// Why: the grey copy is only drawn down to where the colored one covers it for sure.
internal fun getGreyBottom(
    height: Float,
    coloredShare: Float,
): Float = height * (1f - coloredShare + WAVE_HEIGHT).coerceIn(
    minimumValue = 0f,
    maximumValue = 1f,
)
