package com.quare.bibleplanner.core.episodes.domain.model

// Why: cacheKey is the URL without its grant, which changes on every fetch, so image caches key on it.
data class EpisodeImageModel(
    val url: String,
    val cacheKey: String,
)
