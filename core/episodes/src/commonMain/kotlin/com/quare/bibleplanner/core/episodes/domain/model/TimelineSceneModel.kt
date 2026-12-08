package com.quare.bibleplanner.core.episodes.domain.model

// Why: imageCacheKey is the picture's URL without its grant, which changes on every fetch, so image caches key on it.
data class TimelineSceneModel(
    val imageUrl: String,
    val imageCacheKey: String,
    val motion: SceneMotionModel,
    val fromSeconds: Double,
    val toSeconds: Double,
)
