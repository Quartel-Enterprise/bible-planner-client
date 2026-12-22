package com.quare.bibleplanner.core.model.route

import kotlinx.serialization.Serializable

@Serializable
data class VerseNoteNavRoute(
    val bibleVersionId: String,
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: List<Int>,
    val noteId: String?,
    // Why: the selected phrase, in place of the whole text of its verses; null for whole verses.
    val phraseQuote: String?,
) : NavRoute
