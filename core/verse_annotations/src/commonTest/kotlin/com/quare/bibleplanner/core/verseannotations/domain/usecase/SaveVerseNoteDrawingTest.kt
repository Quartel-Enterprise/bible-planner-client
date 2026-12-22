package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SaveVerseNoteUseCase
import com.quare.bibleplanner.core.verseannotations.fake.FakeNoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.fake.noteDrawing
import com.quare.bibleplanner.core.verseannotations.fake.penStroke
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class SaveVerseNoteDrawingTest {
    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private val oldDrawing = noteDrawing()
    private val newDrawing = noteDrawing(listOf(penStroke(), penStroke()))
    private lateinit var useCase: SaveVerseNoteUseCase
    private lateinit var notes: FakeVerseNoteRepository
    private lateinit var drawings: FakeNoteDrawingRepository
    private lateinit var versionsWhenSaved: MutableList<Set<Long>>

    @Test
    fun `GIVEN no note WHEN saving a drawing without text THEN creates a note stamped with it`() = runTest {
        // Given
        prepareScenario(existingNote = null)

        // When
        val result = save(
            noteId = null,
            text = " ",
            drawingEdit = NoteDrawingEdit.Replace(newDrawing),
        )

        // Then
        val note = notes.notes.value.single()
        assertEquals(
            expected = SaveVerseNoteResult.SAVED,
            actual = result,
        )
        assertEquals(
            expected = "",
            actual = note.text,
        )
        assertEquals(
            expected = NOW,
            actual = note.drawingUpdatedAtEpochMillis,
        )
        assertEquals(
            expected = mapOf(note.id to mapOf(NOW to newDrawing)),
            actual = drawings.drawings.value,
        )
    }

    @Test
    fun `GIVEN a note whose drawing nobody saw here WHEN emptying its text THEN keeps the note`() = runTest {
        // Given
        prepareScenario(
            existingNote = existingNote().copy(drawingUpdatedAtEpochMillis = null),
            emptyStatus = NoteDrawingStatus.NOT_DOWNLOADED,
        )
        drawings.drawings.value = emptyMap()

        // When
        save(
            text = "",
            drawingEdit = NoteDrawingEdit.Keep,
        )

        // Then
        assertEquals(
            expected = listOf(""),
            actual = notes.notes.value.map { it.text },
        )
    }

    @Test
    fun `GIVEN no note WHEN saving a text and a drawing THEN the note has both`() = runTest {
        // Given
        prepareScenario(existingNote = null)

        // When
        save(
            noteId = null,
            text = "Texto",
            drawingEdit = NoteDrawingEdit.Replace(newDrawing),
        )

        // Then
        val note = notes.notes.value.single()
        assertEquals(
            expected = "Texto",
            actual = note.text,
        )
        assertTrue(note.hasDrawing)
    }

    @Test
    fun `GIVEN a note with a drawing WHEN emptying its text and keeping the drawing THEN keeps the note`() = runTest {
        // Given
        prepareScenario(existingNote = existingNote())

        // When
        save(
            text = "",
            drawingEdit = NoteDrawingEdit.Keep,
        )

        // Then
        val note = notes.notes.value.single()
        assertEquals(
            expected = OLD,
            actual = note.drawingUpdatedAtEpochMillis,
        )
        assertEquals(
            expected = NOW,
            actual = note.updatedAtEpochMillis,
        )
        assertEquals(
            expected = mapOf(OLD to oldDrawing),
            actual = drawings.drawings.value[NOTE_ID],
        )
        assertTrue(drawings.clearedNoteIds.isEmpty())
    }

    @Test
    fun `GIVEN a note with a drawing WHEN replacing it THEN moves both timestamps and drops the old version`() =
        runTest {
            // Given
            prepareScenario(existingNote = existingNote())

            // When
            save(
                text = "",
                drawingEdit = NoteDrawingEdit.Replace(newDrawing),
            )

            // Then
            val note = notes.notes.value.single()
            assertEquals(
                expected = NOW,
                actual = note.drawingUpdatedAtEpochMillis,
            )
            assertEquals(
                expected = NOW,
                actual = note.updatedAtEpochMillis,
            )
            assertEquals(
                expected = mapOf(NOW to newDrawing),
                actual = drawings.drawings.value[NOTE_ID],
            )
        }

    @Test
    fun `GIVEN a note with a drawing WHEN replacing it THEN the old version is still there as the row is saved`() =
        runTest {
            // Given
            prepareScenario(existingNote = existingNote())

            // When
            save(
                text = "Texto",
                drawingEdit = NoteDrawingEdit.Replace(newDrawing),
            )

            // Then
            assertEquals(
                expected = listOf(setOf(OLD, NOW)),
                actual = versionsWhenSaved,
            )
        }

    @Test
    fun `GIVEN a note with text and a drawing WHEN clearing the drawing THEN asks to remove it after saving`() =
        runTest {
            // Given
            prepareScenario(existingNote = existingNote())

            // When
            save(
                text = "Texto",
                drawingEdit = NoteDrawingEdit.Clear,
            )

            // Then
            val note = notes.notes.value.single()
            assertEquals(
                expected = null,
                actual = note.drawingUpdatedAtEpochMillis,
            )
            assertEquals(
                expected = NOW,
                actual = note.updatedAtEpochMillis,
            )
            assertEquals(
                expected = listOf(NOTE_ID),
                actual = drawings.clearedNoteIds,
            )
            assertEquals(
                expected = listOf(setOf(OLD)),
                actual = versionsWhenSaved,
            )
        }

    @Test
    fun `GIVEN a note without text WHEN clearing its drawing THEN deletes the note`() = runTest {
        // Given
        prepareScenario(existingNote = existingNote())

        // When
        save(
            text = " ",
            drawingEdit = NoteDrawingEdit.Clear,
        )

        // Then
        assertEquals(
            expected = listOf(NOTE_ID),
            actual = notes.deletedNoteIds,
        )
    }

    @Test
    fun `GIVEN a note with a drawing WHEN replacing it with an empty one and no text THEN deletes the note`() =
        runTest {
            // Given
            prepareScenario(existingNote = existingNote())

            // When
            save(
                text = "",
                drawingEdit = NoteDrawingEdit.Replace(noteDrawing(emptyList())),
            )

            // Then
            assertEquals(
                expected = listOf(NOTE_ID),
                actual = notes.deletedNoteIds,
            )
        }

    @Test
    fun `GIVEN a note with a drawing WHEN replacing it with an empty one THEN clears the drawing`() = runTest {
        // Given
        prepareScenario(existingNote = existingNote())

        // When
        save(
            text = "Texto",
            drawingEdit = NoteDrawingEdit.Replace(noteDrawing(listOf(penStroke(emptyList())))),
        )

        // Then
        assertEquals(
            expected = null,
            actual = notes.notes.value
                .single()
                .drawingUpdatedAtEpochMillis,
        )
        assertEquals(
            expected = listOf(NOTE_ID),
            actual = drawings.clearedNoteIds,
        )
    }

    @Test
    fun `GIVEN a drawing over the limit WHEN saving THEN says so and changes nothing`() = runTest {
        // Given
        val existingNote = existingNote()
        prepareScenario(
            existingNote = existingNote,
            isTooLarge = true,
        )

        // When
        val result = save(
            text = "Outro texto",
            drawingEdit = NoteDrawingEdit.Replace(newDrawing),
        )

        // Then
        assertEquals(
            expected = SaveVerseNoteResult.DRAWING_TOO_LARGE,
            actual = result,
        )
        assertEquals(
            expected = listOf(existingNote),
            actual = notes.notes.value,
        )
        assertEquals(
            expected = mapOf(OLD to oldDrawing),
            actual = drawings.drawings.value[NOTE_ID],
        )
        assertTrue(drawings.clearedNoteIds.isEmpty())
    }

    private suspend fun save(
        text: String,
        drawingEdit: NoteDrawingEdit,
        noteId: String? = NOTE_ID,
    ): SaveVerseNoteResult = useCase(
        noteId = noteId,
        chapter = testChapter,
        verseNumbers = listOf(1),
        text = text,
        drawingEdit = drawingEdit,
    )

    private fun existingNote(): VerseNote = VerseNote(
        id = NOTE_ID,
        chapter = testChapter,
        verseNumbers = listOf(1),
        text = "Texto original",
        drawingUpdatedAtEpochMillis = OLD,
        createdAtEpochMillis = OLD,
        updatedAtEpochMillis = OLD,
    )

    private fun prepareScenario(
        existingNote: VerseNote?,
        isTooLarge: Boolean = false,
        emptyStatus: NoteDrawingStatus = NoteDrawingStatus.NONE,
    ) {
        notes = FakeVerseNoteRepository(initialNotes = listOfNotNull(existingNote))
        drawings = FakeNoteDrawingRepository(
            isTooLarge = isTooLarge,
            emptyStatus = emptyStatus,
        )
        existingNote?.let { note ->
            drawings.drawings.value = mapOf(note.id to mapOf<Long, NoteDrawing>(OLD to oldDrawing))
        }
        versionsWhenSaved = mutableListOf()
        useCase = SaveVerseNoteUseCase(
            verseNoteRepository = object : VerseNoteRepository by notes {
                override suspend fun upsert(note: VerseNote) {
                    versionsWhenSaved +=
                        drawings.drawings.value[note.id]
                            .orEmpty()
                            .keys
                    notes.upsert(note)
                }
            },
            noteDrawingRepository = drawings,
            currentTimestampProvider = { NOW },
        )
    }

    private companion object {
        const val NOTE_ID = "note-1"
        const val OLD = 1_000L
        const val NOW = 5_000L
    }
}
