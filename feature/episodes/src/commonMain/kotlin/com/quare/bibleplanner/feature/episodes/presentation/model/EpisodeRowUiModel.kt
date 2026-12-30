package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: chapters are null for an episode that covers none, like a book's introduction.
data class EpisodeRowUiModel(
    val number: Int,
    val title: String,
    // Why: the episode's thumbnail in the language its row is shown in; null shows the generic tile.
    val thumbnailUrl: String?,
    val firstChapter: Int?,
    val lastChapter: Int?,
    val durationMinutes: Int,
    val progressPercent: Int,
    val isFinished: Boolean,
    val isLocked: Boolean,
    val playback: EpisodeRowPlayback,
    val download: EpisodeRowDownload,
)
