package com.quare.bibleplanner.feature.verse.addnote.fake

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterMarginNotes
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveVerseNote
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

/**
 * The notes of a chapter in memory. As in the database, a save is readable at once through [GetVerseNote], but the
 * observed notes only show it when the test calls [publish].
 */
internal class FakeMarginNoteStore(
    initialNotes: List<MarginNote>,
) : GetVerseNote,
    SaveVerseNote,
    ObserveChapterMarginNotes {
    val requests = mutableListOf<SaveNoteRequest>()
    var saveResult = SaveVerseNoteResult.SAVED
    var pendingRead: CompletableDeferred<Unit>? = null
    var pendingSave: CompletableDeferred<Unit>? = null
    var saveFailure: Throwable? = null
    val noteCount: Int
        get() = storedNotes.size

    private val storedNotes = initialNotes.associateBy { it.verseNote.id }.toMutableMap()
    private val observedNotes = MutableStateFlow(initialNotes)
    private var clock = 1_000L

    override suspend fun invoke(noteId: String): VerseNote? = storedNotes[noteId]?.verseNote

    override fun invoke(chapter: ChapterRef): Flow<List<MarginNote>> = observedNotes.onStart { pendingRead?.await() }

    override suspend fun invoke(
        noteId: String?,
        chapter: ChapterRef,
        verseNumbers: List<Int>,
        text: String,
        drawingEdit: NoteDrawingEdit,
    ): SaveVerseNoteResult {
        requests += SaveNoteRequest(
            noteId = noteId,
            verseNumbers = verseNumbers,
            text = text,
            drawingEdit = drawingEdit,
        )
        pendingSave?.await()
        saveFailure?.let { failure -> throw failure }
        if (saveResult == SaveVerseNoteResult.SAVED && noteId != null) {
            write(
                noteId = noteId,
                verseNumbers = verseNumbers,
                text = text,
                drawingEdit = drawingEdit,
            )
        }
        return saveResult
    }

    fun publish() {
        observedNotes.value = storedNotes.values.toList()
    }

    fun putAndPublish(note: MarginNote) {
        storedNotes[note.verseNote.id] = note
        publish()
    }

    fun deleteAllAndPublish() {
        storedNotes.clear()
        publish()
    }

    private fun write(
        noteId: String,
        verseNumbers: List<Int>,
        text: String,
        drawingEdit: NoteDrawingEdit,
    ) {
        val content = when (drawingEdit) {
            NoteDrawingEdit.Keep -> storedNotes[noteId]?.drawingContent ?: drawingContent(NoteDrawingStatus.NONE)

            NoteDrawingEdit.Clear -> drawingContent(NoteDrawingStatus.NONE)

            is NoteDrawingEdit.Replace -> drawingContent(
                status = NoteDrawingStatus.READY,
                drawing = drawingEdit.drawing,
            )
        }
        if (text.isBlank() && content.drawingStatus == NoteDrawingStatus.NONE) {
            storedNotes -= noteId
        } else {
            val now = clock++
            storedNotes[noteId] = MarginNote(
                verseNote = verseNote(
                    id = noteId,
                    verseNumbers = verseNumbers,
                    text = text,
                    drawingUpdatedAt = when (drawingEdit) {
                        NoteDrawingEdit.Keep -> storedNotes[noteId]?.verseNote?.drawingUpdatedAtEpochMillis
                        NoteDrawingEdit.Clear -> null
                        is NoteDrawingEdit.Replace -> now
                    },
                ).copy(updatedAtEpochMillis = now),
                drawingContent = content,
            )
        }
    }
}
