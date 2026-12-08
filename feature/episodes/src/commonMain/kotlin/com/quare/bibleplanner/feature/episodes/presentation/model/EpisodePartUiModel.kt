package com.quare.bibleplanner.feature.episodes.presentation.model

data class EpisodePartUiModel(
    val title: EpisodePartTitleModel,
    val rows: List<EpisodeRowUiModel>,
)
