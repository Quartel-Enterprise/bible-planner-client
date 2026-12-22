package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasGroupState
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasState
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiEvent

// Why: vertical reading has several chapters in one list, each with its own notes, and all of them under one bar.
@Stable
internal class NoteMarginState {
    // Why: a state for each, so a stroke in one chapter doesn't draw the cells of the others again.
    private val chapters = mutableStateMapOf<ChapterRef, MutableState<NoteMarginChapter>>()

    val canvasGroup = NoteCanvasGroupState<NoteMarginSlot>()

    fun isReady(chapter: ChapterRef): Boolean = chapter in chapters

    fun update(
        chapter: ChapterRef,
        marginChapter: NoteMarginChapter,
    ) {
        val chapterState = chapters[chapter]
        if (chapterState == null) {
            chapters[chapter] = mutableStateOf(marginChapter)
        } else {
            chapterState.value = marginChapter
        }
        canvasGroup.onDrawingsReceived(
            isReceived = { slot -> slot.chapter == chapter },
            getDrawing = { slot -> findNote(slot)?.noteDrawing },
        )
    }

    fun getNotes(
        chapter: ChapterRef,
        verseNumber: Int,
    ): List<MarginNoteUiModel> = chapters[chapter]
        ?.value
        ?.getNotes(verseNumber)
        .orEmpty()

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
        chapters[chapter]?.value?.onEvent?.invoke(NoteMarginUiEvent.OnNoteClick(noteId))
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
        chapters[slot.chapter]?.value?.onEvent?.invoke(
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
