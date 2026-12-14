package com.quare.bibleplanner.core.chapterlistening.domain.model

// Why: the URL carries a short-lived grant, so the system players that keep the picture key it on cacheKey instead.
data class NowPlayingArtworkModel(
    val url: String,
    val cacheKey: String,
)
