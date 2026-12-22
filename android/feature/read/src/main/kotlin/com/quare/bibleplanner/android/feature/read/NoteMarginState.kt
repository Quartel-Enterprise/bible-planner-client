package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasGroupState
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasState
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiEvent

// Why: vertical reading has several chapters in one list, each with its own notes, and all of them under one bar.
@Stable
internal class NoteMarginState {
    private val chapters = mutableStateMapOf<ChapterRef, NoteMarginChapter>()

    val canvasGroup = NoteCanvasGroupState<NoteMarginSlot>()

    fun isReady(chapter: ChapterRef): Boolean = chapter in chapters

    fun update(
        chapter: ChapterRef,
        marginChapter: NoteMarginChapter,
    ) {
        chapters[chapter] = marginChapter
        canvasGroup.onDrawingsReceived { slot -> findNote(slot)?.noteDrawing }
    }

    // Why: a note over several verses stands beside the first of them.
    fun getNotes(
        chapter: ChapterRef,
        verseNumber: Int,
    ): List<MarginNoteUiModel> = chapters[chapter]
        ?.marginNotes
        .orEmpty()
        .filter { note -> note.verseNumbers.first() == verseNumber }

    fun getCanvas(slot: NoteMarginSlot): NoteCanvasState = canvasGroup.getOrCreateCanvas(
        key = slot,
        noteDrawing = findNote(slot)?.noteDrawing,
        onDrawingChange = { noteDrawing ->
            sendDrawing(
                slot = slot,
                noteDrawing = noteDrawing,
            )
        },
    )

    fun openNote(
        chapter: ChapterRef,
        noteId: String,
    ) {
        chapters[chapter]?.onEvent?.invoke(NoteMarginUiEvent.OnNoteClick(noteId))
    }

    fun discardStrokes(
        chapter: ChapterRef,
        verseNumber: Int,
    ) {
        canvasGroup.discardDrawing(
            NoteMarginSlot(
                chapter = chapter,
                verseNumber = verseNumber,
                noteIndex = 0,
            ),
        )
    }

    private fun sendDrawing(
        slot: NoteMarginSlot,
        noteDrawing: NoteDrawing,
    ) {
        chapters[slot.chapter]?.onEvent?.invoke(
            NoteMarginUiEvent.OnDrawingChange(
                noteId = findNote(slot)?.noteId,
                verseNumber = slot.verseNumber,
                noteDrawing = noteDrawing,
            ),
        )
    }

    private fun findNote(slot: NoteMarginSlot): MarginNoteUiModel? = getNotes(
        chapter = slot.chapter,
        verseNumber = slot.verseNumber,
    ).getOrNull(slot.noteIndex)
}
