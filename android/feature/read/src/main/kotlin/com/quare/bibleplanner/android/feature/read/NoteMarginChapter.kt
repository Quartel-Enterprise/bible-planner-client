package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiEvent

internal class NoteMarginChapter(
    val marginNotes: List<MarginNoteUiModel>,
    val onEvent: (NoteMarginUiEvent) -> Unit,
)
