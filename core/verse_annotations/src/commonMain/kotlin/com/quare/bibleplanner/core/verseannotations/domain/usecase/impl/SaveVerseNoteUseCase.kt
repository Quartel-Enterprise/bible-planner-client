package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.repository.NoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveVerseNote
import kotlinx.coroutines.flow.first
import kotlin.uuid.Uuid

internal class SaveVerseNoteUseCase(
    private val verseNoteRepository: VerseNoteRepository,
    private val noteDrawingRepository: NoteDrawingRepository,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : SaveVerseNote {
    override suspend fun invoke(
        noteId: String?,
        chapter: ChapterRef,
        verseNumbers: List<Int>,
        text: String,
        drawingEdit: NoteDrawingEdit,
    ): SaveVerseNoteResult {
        val trimmedText = text.trim()
        val existingNote = noteId?.let { verseNoteRepository.getNote(it) }
        val newDrawing = (drawingEdit as? NoteDrawingEdit.Replace)?.drawing?.takeIf { drawing ->
            drawing.strokes.any { stroke -> stroke.strokePoints.isNotEmpty() }
        }
        val isDrawingKept = drawingEdit == NoteDrawingEdit.Keep && existingNote?.hasDrawing == true
        val isEmptied = trimmedText.isEmpty() && newDrawing == null && !isDrawingKept
        if (isEmptied && !isDrawingUnseen(existingNote, drawingEdit)) {
            noteId?.let { verseNoteRepository.delete(it) }
            return SaveVerseNoteResult.SAVED
        }
        val now = currentTimestampProvider.getCurrentTimestamp()
        val id = noteId ?: Uuid.random().toString()
        val isDrawingWritten = newDrawing == null || noteDrawingRepository.save(
            noteId = id,
            drawing = newDrawing,
            drawingUpdatedAtEpochMillis = now,
        )
        if (!isDrawingWritten) return SaveVerseNoteResult.DRAWING_TOO_LARGE
        val drawingUpdatedAt = when {
            newDrawing != null -> now
            isDrawingKept -> existingNote.drawingUpdatedAtEpochMillis
            else -> null
        }
        verseNoteRepository.upsert(
            VerseNote(
                id = id,
                chapter = chapter,
                verseNumbers = verseNumbers,
                text = trimmedText,
                drawingUpdatedAtEpochMillis = drawingUpdatedAt,
                createdAtEpochMillis = existingNote?.createdAtEpochMillis ?: now,
                updatedAtEpochMillis = now,
            ),
        )
        dropReplacedDrawing(
            noteId = id,
            hadDrawing = existingNote?.hasDrawing == true,
            drawingUpdatedAtEpochMillis = drawingUpdatedAt,
        )
        return SaveVerseNoteResult.SAVED
    }

    // Why: a note of an older version may have a drawing only the account knows of, and deleting the note would take it.
    private suspend fun isDrawingUnseen(
        existingNote: VerseNote?,
        drawingEdit: NoteDrawingEdit,
    ): Boolean = existingNote != null &&
        drawingEdit == NoteDrawingEdit.Keep &&
        !noteDrawingRepository
            .observeDrawing(existingNote.id)
            .first()
            .drawingStatus.isEditable

    // Why: only once the row names the new drawing (or none), so an interrupted save still shows the previous one.
    private suspend fun dropReplacedDrawing(
        noteId: String,
        hadDrawing: Boolean,
        drawingUpdatedAtEpochMillis: Long?,
    ) {
        if (drawingUpdatedAtEpochMillis != null) {
            noteDrawingRepository.deleteFiles(
                noteId = noteId,
                keptDrawingUpdatedAtEpochMillis = drawingUpdatedAtEpochMillis,
            )
        } else if (hadDrawing) {
            noteDrawingRepository.clear(
                noteId = noteId,
                clearedAtEpochMillis = currentTimestampProvider.getCurrentTimestamp(),
            )
        }
    }
}
