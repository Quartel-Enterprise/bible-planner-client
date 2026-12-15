package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.ui.geometry.Rect

/*
 * Why: where the episode's mini player last drew its artwork, the window's width and how high the card rested then, so
 * the watch page's minimize lands on the artwork itself (any font size, any change to the card) rather than on a copy of
 * the card's layout. Only one mini player shows at a time, in the app's one window.
 */
internal object EpisodeMiniPlayerArtworkBounds {
    var bounds: Rect? = null
        private set
    var windowWidthPx = 0f
        private set
    var baseInsetPx = 0f
        private set

    fun report(
        bounds: Rect,
        windowWidthPx: Float,
        baseInsetPx: Float,
    ) {
        this.bounds = bounds
        this.windowWidthPx = windowWidthPx
        this.baseInsetPx = baseInsetPx
    }
}
