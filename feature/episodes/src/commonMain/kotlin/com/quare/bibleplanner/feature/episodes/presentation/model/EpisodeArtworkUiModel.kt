package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the episode's first scene; cacheKey is its URL without the grant, which changes on every fetch.
data class EpisodeArtworkUiModel(
    val imageUrl: String,
    val cacheKey: String,
)
