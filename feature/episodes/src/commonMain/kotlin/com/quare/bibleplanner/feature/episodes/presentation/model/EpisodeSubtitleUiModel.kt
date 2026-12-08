package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: speakerName is null unless the person asked to see who speaks before each subtitle.
data class EpisodeSubtitleUiModel(
    val text: String,
    val speakerName: String?,
)
