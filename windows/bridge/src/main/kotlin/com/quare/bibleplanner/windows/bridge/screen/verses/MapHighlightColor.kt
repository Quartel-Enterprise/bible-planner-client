package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor

internal fun HighlightColor.toState(): HighlightColorState {
    val custom = this as? HighlightColor.Custom
    return HighlightColorState(
        key = key,
        hue = custom?.hue,
        saturation = custom?.saturation,
        lightness = custom?.lightness,
    )
}
