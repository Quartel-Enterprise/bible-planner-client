package com.quare.bibleplanner.feature.verse.addnote.presentation.model

sealed interface NoteMarginUiAction {
    // Why: the free limit refused a new note, so the strokes already on the verse's canvas go away.
    data class DiscardStrokes(
        val verseNumber: Int,
    ) : NoteMarginUiAction
}
