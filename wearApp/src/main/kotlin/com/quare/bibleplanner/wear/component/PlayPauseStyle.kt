package com.quare.bibleplanner.wear.component

internal sealed interface PlayPauseStyle {
    data object Filled : PlayPauseStyle

    data class WithProgress(
        val fraction: Float,
    ) : PlayPauseStyle

    // Why: for the always-on screen, where a filled button would stay lit for the whole episode.
    data class Outlined(
        val isRingPlaceKept: Boolean,
    ) : PlayPauseStyle
}
