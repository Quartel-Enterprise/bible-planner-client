package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection

// Why: read only while drawing, so a stylus that moves redraws the verses under it without composing them again.
@Stable
internal class StylusStrokeState {
    var stroke by mutableStateOf<PhraseSelection?>(null)
        private set

    // Why: a number, as two quick strokes may both lift within a frame, and the second one's fade starts over.
    var liftedStrokeNumber by mutableStateOf<Int?>(null)
        private set

    val isLifted: Boolean
        get() = liftedStrokeNumber != null

    var alpha by mutableFloatStateOf(1f)

    private var liftCount = 0

    fun mark(stroke: PhraseSelection) {
        this.stroke = stroke
        liftedStrokeNumber = null
        alpha = 1f
    }

    fun lift() {
        liftedStrokeNumber = ++liftCount
    }

    fun clear() {
        stroke = null
        liftedStrokeNumber = null
    }
}
