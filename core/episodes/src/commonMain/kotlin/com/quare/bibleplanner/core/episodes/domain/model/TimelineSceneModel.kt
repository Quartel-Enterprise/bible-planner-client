package com.quare.bibleplanner.core.episodes.domain.model

data class TimelineSceneModel(
    val imageUrl: String,
    val motion: SceneMotionModel,
    val fromSeconds: Double,
    val toSeconds: Double,
)
