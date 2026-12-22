package com.quare.bibleplanner.feature.verse.addnote.fake

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit

internal data class SaveNoteRequest(
    val noteId: String?,
    val verseNumbers: List<Int>,
    val text: String,
    val drawingEdit: NoteDrawingEdit,
)
