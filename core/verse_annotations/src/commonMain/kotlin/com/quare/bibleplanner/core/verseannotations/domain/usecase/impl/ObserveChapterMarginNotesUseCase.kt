package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.repository.NoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterMarginNotes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveChapterMarginNotesUseCase(
    private val verseNoteRepository: VerseNoteRepository,
    private val noteDrawingRepository: NoteDrawingRepository,
) : ObserveChapterMarginNotes {
    override fun invoke(chapter: ChapterRef): Flow<List<MarginNote>> = combine(
        verseNoteRepository.observeChapterNotes(chapter),
        observeDrawings(chapter),
    ) { notes, drawings ->
        // Why: a new note arrives before its drawing does, and the next emission brings both.
        notes.mapNotNull { note ->
            drawings[note.id]?.let { content ->
                MarginNote(
                    verseNote = note,
                    drawingContent = content,
                )
            }
        }
    }.distinctUntilChanged()

    // Why: keyed on the ids alone, so typing in one note doesn't read every drawing of the chapter again.
    private fun observeDrawings(chapter: ChapterRef): Flow<Map<String, NoteDrawingContent>> = verseNoteRepository
        .observeChapterNotes(chapter)
        .map { notes -> notes.map { it.id } }
        .distinctUntilChanged()
        .flatMapLatest { noteIds ->
            if (noteIds.isEmpty()) {
                flowOf(emptyMap())
            } else {
                combine(noteIds.map(noteDrawingRepository::observeDrawing)) { contents ->
                    noteIds.zip(contents).toMap()
                }
            }
        }
}
