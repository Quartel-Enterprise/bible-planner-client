package com.quare.bibleplanner.feature.verse.addnote.presentation.model

// Why: before the notes are read the list is empty too, and a chapter with no notes must not look the same.
data class NoteMarginUiState(
    val isLoaded: Boolean,
    val marginNotes: List<MarginNoteUiModel>,
)
