package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal data class EpisodeVoteSetCall(
    val bookId: BookId,
    val episode: Int,
    val vote: EpisodeVoteModel?,
    val language: Language,
)
