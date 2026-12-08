package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal data class EpisodeLocaleModel(
    val language: Language,
    val bookNames: Map<BookId, String>,
)
