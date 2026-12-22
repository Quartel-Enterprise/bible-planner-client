package com.quare.bibleplanner.core.verseannotations.domain.model

import com.quare.bibleplanner.core.model.book.ChapterRef

/*
 * Why: the raw points the user touched, the end exclusive; they may come in any order (dragging backwards) and fall in
 * the middle of a word, since PhraseFragment is what snaps them. The same point twice means the word under it.
 */
data class PhraseSelection(
    val chapter: ChapterRef,
    val start: VersePosition,
    val end: VersePosition,
)
