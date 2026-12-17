package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

// Why: the books with an episode kept on this device; isSupported is false where nothing can be downloaded.
internal data class EpisodeDownloadedBooksModel(
    val isSupported: Boolean,
    val bookIds: Set<BookId>,
)
