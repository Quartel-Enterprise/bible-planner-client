package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: chapters are null for an episode that covers none; a locked one offers Pro instead of playing.
data class EpisodeNextUiModel(
    val number: Int,
    val title: String,
    val firstChapter: Int?,
    val lastChapter: Int?,
    val durationMinutes: Int,
    val isLocked: Boolean,
)
