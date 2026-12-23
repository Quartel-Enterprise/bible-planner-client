package com.quare.bibleplanner.core.episodes.domain.model

data class SeriesProgressSummaryModel(
    val listenedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isCompleted: Boolean,
)
