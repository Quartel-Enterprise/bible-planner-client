package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class LoadedBookSeriesState(
    val bookId: String,
    val imageUrl: String?,
    val areCoverAnimationsEnabled: Boolean,
    val finishedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isFinished: Boolean,
    val continueAction: ContinueActionState?,
    val isStarting: Boolean,
)
