package com.quare.bibleplanner.android.designsystem.episode

internal enum class EpisodeArtImageState {
    // Why: no thumbnail to show, or it couldn't load; the tile draws its own art.
    ABSENT,
    LOADING,
    SHOWN,
}
