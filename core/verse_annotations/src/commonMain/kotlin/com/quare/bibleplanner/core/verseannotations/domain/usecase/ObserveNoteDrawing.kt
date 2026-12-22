package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import kotlinx.coroutines.flow.Flow

fun interface ObserveNoteDrawing {
    operator fun invoke(noteId: String): Flow<NoteDrawingContent>
}
