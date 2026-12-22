package com.quare.bibleplanner.feature.verse.addnote.presentation.mapper

import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginDrawingDraft
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiState

internal class NoteMarginUiStateMapper {
    fun map(
        notes: List<MarginNote>,
        drafts: Map<String, MarginDrawingDraft>,
    ): NoteMarginUiState {
        val storedNotes = notes.map { note ->
            val draft = drafts[note.verseNote.id]?.takeIf { it.isShownOver(note) }
            if (draft == null) note.toUiModel() else note.toUiModel().withDraft(draft)
        }
        val storedIds = notes.map { it.verseNote.id }.toSet()
        val newNotes = drafts.values
            .filter { it.noteId !in storedIds && it.baseVersion == null && it.noteDrawing.strokes.isNotEmpty() }
            .map(::createNewNote)
        return NoteMarginUiState(
            marginNotes = (storedNotes + newNotes).sortedBy { it.verseNumbers.min() },
        )
    }

    private fun MarginDrawingDraft.isShownOver(note: MarginNote): Boolean =
        !isSaved || note.verseNote.drawingUpdatedAtEpochMillis == baseVersion

    private fun MarginNote.toUiModel(): MarginNoteUiModel = MarginNoteUiModel(
        noteId = verseNote.id,
        verseNumbers = verseNote.verseNumbers.sorted(),
        typedText = verseNote.text,
        noteDrawing = drawingContent.drawing,
        drawingStatus = drawingContent.drawingStatus,
        isDrawingEditable = drawingContent.drawingStatus == NoteDrawingStatus.NONE ||
            drawingContent.drawingStatus == NoteDrawingStatus.READY,
        isDrawingTooLarge = false,
    )

    private fun createNewNote(draft: MarginDrawingDraft): MarginNoteUiModel = MarginNoteUiModel(
        noteId = draft.noteId,
        verseNumbers = listOf(draft.verseNumber),
        typedText = "",
        noteDrawing = null,
        drawingStatus = NoteDrawingStatus.NONE,
        isDrawingEditable = true,
        isDrawingTooLarge = false,
    ).withDraft(draft)

    private fun MarginNoteUiModel.withDraft(draft: MarginDrawingDraft): MarginNoteUiModel {
        val hasStrokes = draft.noteDrawing.strokes.isNotEmpty()
        return copy(
            noteDrawing = draft.noteDrawing.takeIf { hasStrokes },
            drawingStatus = if (hasStrokes) NoteDrawingStatus.READY else NoteDrawingStatus.NONE,
            isDrawingTooLarge = draft.isTooLarge,
        )
    }
}
