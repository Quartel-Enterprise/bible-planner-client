package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class LoadedBookSeriesState(
    val imageUrl: String?,
    val finishedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isFinished: Boolean,
    val continueAction: ContinueActionState?,
    val isStarting: Boolean,
)
