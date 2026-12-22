package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// Why: read only while drawing, so a stylus that moves redraws the verses under it without composing them again.
@Stable
internal class StylusStrokeState {
    var stroke by mutableStateOf<StylusStroke?>(null)
        private set

    var isLifted by mutableStateOf(false)
        private set

    var alpha by mutableFloatStateOf(1f)

    fun mark(stroke: StylusStroke) {
        this.stroke = stroke
        isLifted = false
        alpha = 1f
    }

    fun lift() {
        isLifted = true
    }

    fun clear() {
        stroke = null
        isLifted = false
    }
}
