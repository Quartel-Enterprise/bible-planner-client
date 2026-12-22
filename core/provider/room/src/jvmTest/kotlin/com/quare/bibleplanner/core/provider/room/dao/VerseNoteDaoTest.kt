package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.UNKNOWN_DRAWING_UPDATED_AT
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteVerseEntity
import com.quare.bibleplanner.core.provider.room.relation.VerseNoteDrawingState
import com.quare.bibleplanner.core.provider.room.relation.VerseNoteWithVerses
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class VerseNoteDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: VerseNoteDao

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
        dao = database.verseNoteDao()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN a note WHEN editing its passage THEN replaces the verses it covers`() = runTest {
        // Given
        dao.upsertNote(
            note = note(updatedAt = 10L),
            verses = verses(1, 2),
        )

        // When
        dao.upsertNote(
            note = note(updatedAt = 20L),
            verses = verses(5),
        )

        // Then
        assertEquals(
            expected = VerseNoteWithVerses(
                note = note(updatedAt = 20L),
                verses = verses(5),
            ),
            actual = dao.getNoteById(NOTE_ID),
        )
    }

    @Test
    fun `GIVEN notes WHEN observing a chapter THEN lists its live notes only`() = runTest {
        // Given
        dao.upsertNote(
            note = note(updatedAt = 10L),
            verses = verses(1),
        )
        dao.upsertNote(
            note = note(
                id = "deleted",
                updatedAt = 10L,
            ),
            verses = verses(2),
        )
        dao.markNoteDeleted(
            noteId = "deleted",
            updatedAt = 30L,
        )

        // When
        val notes = dao
            .getChapterNotesFlow(
                bibleVersionId = VERSION_ID,
                bookId = BOOK_ID,
                chapterNumber = CHAPTER,
            ).first()

        // Then
        assertEquals(
            expected = listOf(NOTE_ID),
            actual = notes.map { it.note.id },
        )
        assertEquals(
            expected = listOf(NOTE_ID, "deleted"),
            actual = dao.getPendingSyncNotesFlow().first().map { it.note.id },
        )
    }

    @Test
    fun `GIVEN a pending note WHEN marking it synced THEN it is no longer pending`() = runTest {
        // Given
        dao.upsertNote(
            note = note(updatedAt = 10L),
            verses = verses(1),
        )

        // When
        dao.markNoteSynced(
            noteId = NOTE_ID,
            syncedUpdatedAt = 10L,
        )

        // Then
        assertTrue(dao.getPendingSyncNotes().isEmpty())
    }

    @Test
    fun `GIVEN an unknown note WHEN applying a remote one THEN inserts it with its passage`() = runTest {
        // When
        dao.applyRemoteNote(
            note = note(
                updatedAt = 10L,
                isPendingSync = false,
            ),
            verses = verses(3, 4),
        )

        // Then
        assertEquals(
            expected = verses(3, 4),
            actual = dao.getNoteById(NOTE_ID)?.verses,
        )
    }

    @Test
    fun `GIVEN an older synced note WHEN applying a newer remote one THEN moves it to the remote passage`() = runTest {
        // Given
        dao.applyRemoteNote(
            note = note(
                updatedAt = 10L,
                isPendingSync = false,
            ),
            verses = verses(1),
        )

        // When
        dao.applyRemoteNote(
            note = note(
                updatedAt = 20L,
                isPendingSync = false,
                text = "Edited elsewhere",
            ),
            verses = verses(2),
        )

        // Then
        val stored = dao.getNoteById(NOTE_ID)
        assertEquals(
            expected = "Edited elsewhere",
            actual = stored?.note?.text,
        )
        assertEquals(
            expected = verses(2),
            actual = stored?.verses,
        )
    }

    @Test
    fun `GIVEN a pending local note WHEN applying a remote one THEN keeps the local passage`() = runTest {
        // Given
        dao.upsertNote(
            note = note(updatedAt = 10L),
            verses = verses(1),
        )

        // When
        dao.applyRemoteNote(
            note = note(
                updatedAt = 20L,
                isPendingSync = false,
                text = "Edited elsewhere",
            ),
            verses = verses(2),
        )

        // Then
        assertEquals(
            expected = VerseNoteWithVerses(
                note = note(updatedAt = 10L),
                verses = verses(1),
            ),
            actual = dao.getNoteById(NOTE_ID),
        )
    }

    @Test
    fun `GIVEN notes WHEN deleting all THEN none is left`() = runTest {
        // Given
        dao.upsertNote(
            note = note(updatedAt = 10L),
            verses = verses(1),
        )

        // When
        dao.deleteAllNotes()

        // Then
        assertTrue(dao.getPendingSyncNotes().isEmpty())
    }

    @Test
    fun `GIVEN live and deleted notes WHEN counting THEN counts the live ones only`() = runTest {
        // Given
        dao.upsertNote(
            note = note(updatedAt = 10L),
            verses = verses(1),
        )
        dao.upsertNote(
            note = note(
                id = "other",
                updatedAt = 10L,
            ),
            verses = verses(2),
        )
        dao.upsertNote(
            note = note(
                id = "deleted",
                updatedAt = 10L,
            ),
            verses = verses(3),
        )
        dao.markNoteDeleted(
            noteId = "deleted",
            updatedAt = 30L,
        )

        // When
        val count = dao.countActiveNotes()

        // Then
        assertEquals(
            expected = 2,
            actual = count,
        )
    }

    @Test
    fun `GIVEN live and deleted notes with a drawing WHEN observing its timestamp THEN only the live one has it`() =
        runTest {
            // Given
            dao.upsertNote(
                note(
                    updatedAt = 10L,
                    drawingUpdatedAt = 5L,
                ),
            )
            dao.upsertNote(
                note(
                    id = "deleted",
                    updatedAt = 10L,
                    drawingUpdatedAt = 5L,
                    isDeleted = true,
                ),
            )

            // When
            val timestamps = listOf(NOTE_ID, "deleted", "missing").map { noteId ->
                dao.getNoteDrawingUpdatedAtFlow(noteId).first()
            }

            // Then
            assertEquals(
                expected = listOf(5L, null, null),
                actual = timestamps,
            )
        }

    @Test
    fun `GIVEN live and deleted notes WHEN reading the drawing states THEN tells both`() = runTest {
        // Given
        dao.upsertNote(
            note(
                updatedAt = 10L,
                drawingUpdatedAt = 5L,
            ),
        )
        dao.upsertNote(
            note(
                id = "deleted",
                updatedAt = 20L,
                isDeleted = true,
            ),
        )

        // When
        val states = dao.getNoteDrawingStates()

        // Then
        assertEquals(
            expected = setOf(
                VerseNoteDrawingState(
                    id = NOTE_ID,
                    drawingUpdatedAtEpochMillis = 5L,
                    isDeleted = false,
                    updatedAtEpochMillis = 10L,
                ),
                VerseNoteDrawingState(
                    id = "deleted",
                    drawingUpdatedAtEpochMillis = null,
                    isDeleted = true,
                    updatedAtEpochMillis = 20L,
                ),
            ),
            actual = states.toSet(),
        )
        assertEquals(
            expected = states,
            actual = dao.getNoteDrawingStatesFlow().first(),
        )
    }

    @Test
    fun `GIVEN a deleted note with a drawing WHEN clearing it THEN moves the row one millisecond as pending`() =
        runTest {
            // Given
            val deleted = note(
                updatedAt = 10L,
                isPendingSync = false,
                drawingUpdatedAt = 5L,
                isDeleted = true,
            )
            dao.upsertNote(deleted)

            // When
            dao.clearDeletedNoteDrawing(
                noteId = NOTE_ID,
                expectedUpdatedAt = 10L,
            )

            // Then
            assertEquals(
                expected = deleted.copy(
                    drawingUpdatedAtEpochMillis = null,
                    updatedAtEpochMillis = 11L,
                    isPendingSync = true,
                ),
                actual = dao.getNoteById(NOTE_ID)?.note,
            )
        }

    @Test
    fun `GIVEN a live note and one changed since WHEN clearing their drawings THEN leaves both`() = runTest {
        // Given
        val live = note(
            updatedAt = 10L,
            drawingUpdatedAt = 5L,
        )
        val changed = note(
            id = "changed",
            updatedAt = 11L,
            drawingUpdatedAt = 5L,
            isDeleted = true,
        )
        val notes = listOf(live, changed)
        notes.forEach { dao.upsertNote(it) }

        // When
        notes.forEach { note ->
            dao.clearDeletedNoteDrawing(
                noteId = note.id,
                expectedUpdatedAt = 10L,
            )
        }

        // Then
        assertEquals(
            expected = notes,
            actual = notes.map { dao.getNoteById(it.id)?.note },
        )
    }

    @Test
    fun `GIVEN a deleted note whose drawing is unknown WHEN getting its drawing state THEN brings both as they are`() =
        runTest {
            // Given
            dao.upsertNote(
                note(
                    updatedAt = 10L,
                    drawingUpdatedAt = UNKNOWN_DRAWING_UPDATED_AT,
                    isDeleted = true,
                ),
            )

            // When
            val states = listOf(NOTE_ID, "missing").map { noteId -> dao.getNoteDrawingState(noteId) }

            // Then
            assertEquals(
                expected = listOf(
                    VerseNoteDrawingState(
                        id = NOTE_ID,
                        drawingUpdatedAtEpochMillis = UNKNOWN_DRAWING_UPDATED_AT,
                        isDeleted = true,
                        updatedAtEpochMillis = 10L,
                    ),
                    null,
                ),
                actual = states,
            )
        }

    @Test
    fun `GIVEN notes an older version synced WHEN the same remote ones come again THEN learn of their drawings`() =
        runTest {
            // Given
            val unknown = note(
                updatedAt = 10L,
                isPendingSync = false,
                drawingUpdatedAt = UNKNOWN_DRAWING_UPDATED_AT,
            )
            dao.upsertNote(unknown)
            dao.upsertNote(
                unknown.copy(
                    id = "pending",
                    isPendingSync = true,
                ),
            )
            val drawingBefore = dao.getNoteDrawingUpdatedAtFlow(NOTE_ID).first()

            // When
            listOf(NOTE_ID, "pending").forEach { id ->
                dao.applyRemoteNote(
                    note = unknown.copy(
                        id = id,
                        drawingUpdatedAtEpochMillis = 9L,
                    ),
                    verses = emptyList(),
                )
            }

            // Then
            assertEquals(
                expected = UNKNOWN_DRAWING_UPDATED_AT,
                actual = drawingBefore,
            )
            assertEquals(
                expected = listOf(9L, UNKNOWN_DRAWING_UPDATED_AT),
                actual = listOf(NOTE_ID, "pending").map { id ->
                    dao.getNoteById(id)?.note?.drawingUpdatedAtEpochMillis
                },
            )
        }

    @Test
    fun `GIVEN synced notes WHEN applying newer remote ones THEN bring the remote drawing or its absence`() = runTest {
        // Given
        val local = listOf(
            note(
                id = "drawn",
                updatedAt = 10L,
                isPendingSync = false,
            ),
            note(
                id = "cleared",
                updatedAt = 10L,
                isPendingSync = false,
                drawingUpdatedAt = 5L,
            ),
        )
        local.forEach { dao.upsertNote(it) }

        // When
        listOf(20L, null)
            .zip(local) { drawingUpdatedAt, note ->
                note.copy(
                    updatedAtEpochMillis = 20L,
                    drawingUpdatedAtEpochMillis = drawingUpdatedAt,
                )
            }.forEach { remote ->
                dao.applyRemoteNote(
                    note = remote,
                    verses = emptyList(),
                )
            }

        // Then
        assertEquals(
            expected = listOf(20L, null),
            actual = local.map { dao.getNoteById(it.id)?.note?.drawingUpdatedAtEpochMillis },
        )
    }

    private fun verses(vararg numbers: Int): List<VerseNoteVerseEntity> = numbers.mapIndexed { index, number ->
        VerseNoteVerseEntity(
            noteId = NOTE_ID,
            verseNumber = number,
            position = index,
        )
    }

    private fun note(
        updatedAt: Long,
        id: String = NOTE_ID,
        isPendingSync: Boolean = true,
        text: String = "A note",
        drawingUpdatedAt: Long? = null,
        isDeleted: Boolean = false,
    ): VerseNoteEntity = VerseNoteEntity(
        id = id,
        bibleVersionId = VERSION_ID,
        bookId = BOOK_ID,
        chapterNumber = CHAPTER,
        text = text,
        drawingUpdatedAtEpochMillis = drawingUpdatedAt,
        isDeleted = isDeleted,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = updatedAt,
        isPendingSync = isPendingSync,
    )

    private companion object {
        const val NOTE_ID = "note-1"
        const val VERSION_ID = "ACF"
        const val BOOK_ID = "GEN"
        const val CHAPTER = 1
    }
}
