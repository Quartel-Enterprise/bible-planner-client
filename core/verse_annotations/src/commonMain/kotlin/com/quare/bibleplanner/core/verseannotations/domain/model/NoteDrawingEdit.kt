package com.quare.bibleplanner.core.verseannotations.domain.model

sealed interface NoteDrawingEdit {
    data object Keep : NoteDrawingEdit

    data object Clear : NoteDrawingEdit

    data class Replace(
        val drawing: NoteDrawing,
    ) : NoteDrawingEdit
}
