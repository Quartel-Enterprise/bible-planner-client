package com.quare.bibleplanner.windows.bridge.screen.books

import kotlinx.serialization.Serializable

/*
 * Why: a passage the search names ("gn 1:13"), opened by its title. verseText is null for a whole chapter, which the
 * row names by its number out of chapterCount, and for a verse whose text status says why there is none.
 */
@Serializable
internal data class BookPassageState(
    val title: String,
    val chapterNumber: Int,
    val chapterCount: Int,
    val isChapterRead: Boolean,
    val textStatus: PassageTextStatus,
    val verseText: String?,
)
