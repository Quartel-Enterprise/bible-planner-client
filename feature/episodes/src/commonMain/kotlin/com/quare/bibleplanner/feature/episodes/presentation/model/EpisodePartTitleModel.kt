package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the server titles the parts in Portuguese only, so other languages name them by their episode range.
sealed interface EpisodePartTitleModel {
    data object Introduction : EpisodePartTitleModel

    data class Named(
        val title: String,
    ) : EpisodePartTitleModel

    data class Range(
        val firstEpisode: Int,
        val lastEpisode: Int,
    ) : EpisodePartTitleModel
}
