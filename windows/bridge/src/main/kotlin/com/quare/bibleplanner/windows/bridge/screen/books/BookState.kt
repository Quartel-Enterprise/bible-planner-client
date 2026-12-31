package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.windows.bridge.screen.cover.BookCoverState
import kotlinx.serialization.Serializable

/*
 * Why: progress is the read share from 0 to 1, and the two texts are the ones every UI shows ("3 / 50", "6%"). cover is
 * null until the finales seen are read, and the book keeps its icon meanwhile.
 */
@Serializable
internal data class BookState(
    val id: String,
    val name: String,
    val chapterProgressText: String,
    val progress: Float,
    val percentageText: String,
    val isCompleted: Boolean,
    val isFavorite: Boolean,
    val cover: BookCoverState?,
)
