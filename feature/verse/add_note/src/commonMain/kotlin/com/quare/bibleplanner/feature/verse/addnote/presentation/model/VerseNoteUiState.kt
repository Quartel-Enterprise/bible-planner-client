package com.quare.bibleplanner.feature.verse.addnote.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

data class VerseNoteUiState(
    val bookId: BookId,
    val chapterNumber: Int,
    val verseNumbers: List<Int>,
    val quote: String,
    // Why: the quote is a phrase of the verses; the note belongs to the verses, so reopening it quotes them whole.
    val isPhraseQuote: Boolean,
    val text: String,
    val isSaveEnabled: Boolean,
    val isExisting: Boolean,
    val isDeleteConfirmationVisible: Boolean,
)
