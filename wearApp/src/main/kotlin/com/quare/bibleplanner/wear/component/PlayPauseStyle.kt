package com.quare.bibleplanner.wear.component

internal sealed interface PlayPauseStyle {
    data class WithProgress(
        val fraction: Float,
    ) : PlayPauseStyle

    // Why: for the always-on screen, where a filled button would stay lit for as long as the audio plays.
    data object Outlined : PlayPauseStyle
}
