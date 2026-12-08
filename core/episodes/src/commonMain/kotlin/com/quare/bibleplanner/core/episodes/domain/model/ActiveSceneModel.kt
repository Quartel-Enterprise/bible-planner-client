package com.quare.bibleplanner.core.episodes.domain.model

// Why: [progress] runs from 0 to 1 across the scene, for the slow zoom or pan drawn over it.
data class ActiveSceneModel(
    val scene: TimelineSceneModel,
    val progress: Double,
)
