package com.quare.bibleplanner.feature.verse.addnote.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus

/*
 * Why: typedText is empty in a note written only by hand. noteDrawing already holds what was just drawn, before it is
 * saved, so the margin never jumps back to the previous strokes while a save is on its way.
 */
data class MarginNoteUiModel(
    val noteId: String,
    val verseNumbers: List<Int>,
    val typedText: String,
    val noteDrawing: NoteDrawing?,
    val drawingStatus: NoteDrawingStatus,
    val isDrawingEditable: Boolean,
    val isDrawingTooLarge: Boolean,
)
