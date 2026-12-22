package com.quare.bibleplanner.feature.verse.addnote.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus

/*
 * Why: noteDrawing is what the canvas shows, the strokes drawn since included. A drawing that is still on its way, or
 * that a newer app wrote, has none and isn't editable, or drawing over the empty canvas would replace it.
 */
data class VerseNoteUiState(
    val bookId: BookId,
    val chapterNumber: Int,
    val verseNumbers: List<Int>,
    val quote: String,
    // Why: the quote is a phrase of the verses; the note belongs to the verses, so reopening it quotes them whole.
    val isPhraseQuote: Boolean,
    val text: String,
    val inputMode: VerseNoteInputMode,
    val noteDrawing: NoteDrawing?,
    val drawingStatus: NoteDrawingStatus,
    val isDrawingEditable: Boolean,
    val isDrawingTooLarge: Boolean,
    val isSaveEnabled: Boolean,
    val isExisting: Boolean,
    val isDeleteConfirmationVisible: Boolean,
    val isClearDrawingConfirmationVisible: Boolean,
)
