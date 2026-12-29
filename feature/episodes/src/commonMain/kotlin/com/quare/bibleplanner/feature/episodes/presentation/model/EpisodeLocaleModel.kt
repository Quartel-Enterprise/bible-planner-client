package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal data class EpisodeLocaleModel(
    val language: Language,
    val bookNames: Map<BookId, String>,
)

internal fun EpisodeLocaleModel.getBookName(bookId: BookId): String = bookNames.getBookName(bookId)

internal fun Map<BookId, String>.getBookName(bookId: BookId): String = this[bookId] ?: bookId.name
