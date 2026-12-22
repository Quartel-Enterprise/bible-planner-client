package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult

fun interface SaveVerseNote {
    // Why: a note left with neither text nor drawing is deleted, so clearing and saving never leaves an empty card.
    suspend operator fun invoke(
        noteId: String?,
        chapter: ChapterRef,
        verseNumbers: List<Int>,
        text: String,
        drawingEdit: NoteDrawingEdit,
    ): SaveVerseNoteResult
}
