package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import kotlinx.serialization.Serializable

// Why: key says it is the same scene when a renewed grant changes imageUrl. progress goes from 0 to 1.
@Serializable
internal data class StageSceneState(
    val key: String,
    val imageUrl: String,
    val motion: SceneMotionModel,
    val progress: Double,
)
