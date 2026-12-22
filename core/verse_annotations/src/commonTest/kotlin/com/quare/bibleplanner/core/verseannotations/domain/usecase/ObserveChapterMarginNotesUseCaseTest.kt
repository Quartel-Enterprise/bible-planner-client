package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveChapterMarginNotesUseCase
import com.quare.bibleplanner.core.verseannotations.fake.FakeNoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.fake.noteDrawing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveChapterMarginNotesUseCaseTest {
    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private val handwritten = note(
        id = "handwritten",
        drawingUpdatedAt = 10L,
    )
    private val typed = note(
        id = "typed",
        drawingUpdatedAt = null,
    )
    private val withDrawing = NoteDrawingContent(
        drawingStatus = NoteDrawingStatus.READY,
        drawing = noteDrawing(),
    )
    private val withoutDrawing = NoteDrawingContent(
        drawingStatus = NoteDrawingStatus.NONE,
        drawing = null,
    )
    private lateinit var notes: FakeVerseNoteRepository
    private lateinit var drawings: FakeNoteDrawingRepository
    private lateinit var emissions: MutableList<List<MarginNote>>
    private lateinit var useCase: ObserveChapterMarginNotesUseCase

    @Test
    fun `GIVEN notes of two chapters WHEN observing one THEN pairs each of its notes with its drawing`() = runTest {
        // Given
        prepareScenario(
            listOf(
                handwritten,
                typed,
                handwritten.copy(
                    id = "elsewhere",
                    chapter = testChapter.copy(chapterNumber = 4),
                ),
            ),
        )

        // When
        collectEmissions()

        // Then
        assertEquals(
            expected = listOf(
                MarginNote(
                    verseNote = handwritten,
                    drawingContent = withDrawing,
                ),
                MarginNote(
                    verseNote = typed,
                    drawingContent = withoutDrawing,
                ),
            ),
            actual = emissions.last(),
        )
    }

    @Test
    fun `GIVEN a chapter without notes WHEN observing it THEN gives an empty list`() = runTest {
        // Given
        prepareScenario(emptyList())

        // When
        collectEmissions()

        // Then
        assertEquals(
            expected = listOf(emptyList()),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN an observed chapter WHEN a note is added and another removed THEN follows both`() = runTest {
        // Given
        prepareScenario(listOf(handwritten))
        collectEmissions()

        // When
        notes.notes.value = listOf(typed)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                MarginNote(
                    verseNote = typed,
                    drawingContent = withoutDrawing,
                ),
            ),
            actual = emissions.last(),
        )
    }

    @Test
    fun `GIVEN an observed note WHEN its drawing arrives THEN shows it`() = runTest {
        // Given
        prepareScenario(listOf(typed))
        collectEmissions()

        // When
        drawings.drawings.value = mapOf(typed.id to mapOf(20L to noteDrawing()))
        runCurrent()

        // Then
        assertEquals(
            expected = withDrawing,
            actual = emissions.last().single().drawingContent,
        )
    }

    private fun TestScope.collectEmissions() {
        backgroundScope.launch { useCase(testChapter).collect { emissions += it } }
        runCurrent()
    }

    private fun note(
        id: String,
        drawingUpdatedAt: Long?,
    ): VerseNote = VerseNote(
        id = id,
        chapter = testChapter,
        verseNumbers = listOf(1),
        text = "Texto",
        drawingUpdatedAtEpochMillis = drawingUpdatedAt,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L,
    )

    private fun prepareScenario(initialNotes: List<VerseNote>) {
        emissions = mutableListOf()
        notes = FakeVerseNoteRepository(initialNotes = initialNotes)
        drawings = FakeNoteDrawingRepository()
        drawings.drawings.value = initialNotes
            .filter { it.hasDrawing }
            .associate { it.id to mapOf(10L to noteDrawing()) }
        useCase = ObserveChapterMarginNotesUseCase(
            verseNoteRepository = notes,
            noteDrawingRepository = drawings,
        )
    }
}
