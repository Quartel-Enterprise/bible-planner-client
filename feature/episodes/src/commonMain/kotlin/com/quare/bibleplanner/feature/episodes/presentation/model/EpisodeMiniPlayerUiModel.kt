package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: the times are whole seconds rather than a Duration, which reaches Swift and JavaScript as an encoded Long;
 * artwork is null until the episode's files load, progress while the episode can't load, which has no place to show.
 */
data class EpisodeMiniPlayerUiModel(
    val bookId: BookId,
    val episodeNumber: Int,
    val title: String,
    val seriesTitle: String,
    val artwork: EpisodeArtworkUiModel?,
    val status: EpisodePlayerStatus,
    val progress: Float?,
    val remainingSeconds: Int,
)
