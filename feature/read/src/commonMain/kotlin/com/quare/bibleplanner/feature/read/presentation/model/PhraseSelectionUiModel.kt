package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition

/*
 * Why: where the two handles go, and the words between them. The end is exclusive: its handle hangs after the last
 * selected letter.
 */
data class PhraseSelectionUiModel(
    val chapter: ChapterRef,
    val start: VersePosition,
    val end: VersePosition,
    val quote: String,
)
