package com.quare.bibleplanner.feature.episodes.presentation.model

internal fun EpisodeFilterType.toAnalyticsValue(): String = when (this) {
    EpisodeFilterType.OldTestament -> "old_testament"
    EpisodeFilterType.NewTestament -> "new_testament"
    EpisodeFilterType.NotStarted -> "not_started"
    EpisodeFilterType.InProgress -> "in_progress"
    EpisodeFilterType.Completed -> "completed"
    EpisodeFilterType.Downloaded -> "downloaded"
}
