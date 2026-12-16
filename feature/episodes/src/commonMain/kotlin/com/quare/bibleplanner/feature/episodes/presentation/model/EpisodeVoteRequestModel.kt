package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

// Why: a vote to save, kept while the person signs in; a null vote clears it, language is the audio heard.
internal data class EpisodeVoteRequestModel(
    val bookId: BookId,
    val episodeNumber: Int,
    val vote: EpisodeVoteModel?,
    val language: Language,
)
