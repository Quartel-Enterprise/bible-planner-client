package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal data class EpisodeGrantKey(
    val bookId: BookId,
    val episode: Int,
    val language: Language,
)
