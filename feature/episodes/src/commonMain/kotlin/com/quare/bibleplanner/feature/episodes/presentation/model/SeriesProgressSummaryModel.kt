package com.quare.bibleplanner.feature.episodes.presentation.model

internal data class SeriesProgressSummaryModel(
    val listenedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isCompleted: Boolean,
)
