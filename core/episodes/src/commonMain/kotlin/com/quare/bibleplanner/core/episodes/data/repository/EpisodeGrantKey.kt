package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

// Why: a grant belongs to the account that got it, so signing out or switching accounts asks the function again.
internal data class EpisodeGrantKey(
    val userId: String?,
    val bookId: BookId,
    val episode: Int,
    val language: Language,
)
