package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import com.quare.bibleplanner.windows.bridge.screen.cover.BookCoverState
import kotlinx.serialization.Serializable

/*
 * Why: the synopsis is a bundled text of the shared code, in the app's language, so it comes with the book.
 * coverPassages are references without the book's name ("3:15–17"), the finale's only once it was seen.
 */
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
    val cover: BookCoverState?,
    val areCoverAnimationsEnabled: Boolean,
    val coverPassages: List<String>,
    val isFinalePlaying: Boolean,
)
