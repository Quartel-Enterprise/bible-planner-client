package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesCardState(
    val bookId: String,
    val name: String,
    val imageUrl: String?,
    val finishedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isFinished: Boolean,
    val isComingSoon: Boolean,
)
