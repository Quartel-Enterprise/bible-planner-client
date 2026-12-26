package com.quare.bibleplanner.windows.bridge.screen.books

import kotlinx.serialization.Serializable

/*
 * Why: a search that names a chapter or a verse its book doesn't have. verseNumber is null for a chapter, whose count
 * is the book's chapters; a verse's count is the chapter's verses.
 */
@Serializable
internal data class ReferenceNoticeState(
    val bookName: String,
    val chapterNumber: Int,
    val verseNumber: Int?,
    val count: Int,
)
