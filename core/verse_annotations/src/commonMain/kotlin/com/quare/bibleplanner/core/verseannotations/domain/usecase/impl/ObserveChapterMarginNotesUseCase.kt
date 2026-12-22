package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.repository.NoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterMarginNotes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveChapterMarginNotesUseCase(
    private val verseNoteRepository: VerseNoteRepository,
    private val noteDrawingRepository: NoteDrawingRepository,
) : ObserveChapterMarginNotes {
    // Why: shared, so one read of the chapter's notes answers both the notes and which drawings to follow.
    override fun invoke(chapter: ChapterRef): Flow<List<MarginNote>> = channelFlow {
        val chapterNotes = verseNoteRepository
            .observeChapterNotes(chapter)
            .shareIn(
                scope = this,
                started = SharingStarted.Lazily,
                replay = 1,
            )
        combine(
            chapterNotes,
            observeDrawings(chapterNotes),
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
        }.collect { marginNotes -> send(marginNotes) }
    }.distinctUntilChanged()

    // Why: keyed on the ids alone, so typing in one note doesn't read every drawing of the chapter again.
    private fun observeDrawings(chapterNotes: Flow<List<VerseNote>>): Flow<Map<String, NoteDrawingContent>> =
        chapterNotes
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
