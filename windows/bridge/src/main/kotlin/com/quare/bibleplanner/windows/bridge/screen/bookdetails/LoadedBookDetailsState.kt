package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import kotlinx.serialization.Serializable

// Why: the synopsis is a bundled text of the shared code, in the app's language, so it comes with the book.
@Serializable
internal data class LoadedBookDetailsState(
    val bookId: String,
    val groupKey: String,
    val synopsis: String,
    val chapters: List<ChapterState>,
    val progress: Float,
    val readPercentage: Int,
    val readChaptersCount: Int,
    val areAllChaptersRead: Boolean,
    val isFavorite: Boolean,
    val isSynopsisExpanded: Boolean,
    val isConfirmingUnmarkAll: Boolean,
)
