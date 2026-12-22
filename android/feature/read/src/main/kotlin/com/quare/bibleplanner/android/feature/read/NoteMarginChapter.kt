package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiEvent

internal class NoteMarginChapter(
    marginNotes: List<MarginNoteUiModel>,
    val onEvent: (NoteMarginUiEvent) -> Unit,
) {
    // Why: a note over several verses stands beside the first of them.
    private val notesByVerse: Map<Int, List<MarginNoteUiModel>> = marginNotes.groupBy { note ->
        note.verseNumbers.first()
    }

    fun getNotes(verseNumber: Int): List<MarginNoteUiModel> = notesByVerse[verseNumber].orEmpty()
}
