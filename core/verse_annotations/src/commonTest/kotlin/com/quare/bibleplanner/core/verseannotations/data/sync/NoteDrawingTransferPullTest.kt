package com.quare.bibleplanner.core.verseannotations.data.sync

import com.quare.bibleplanner.core.provider.room.entity.VerseNoteEntity
import com.quare.bibleplanner.core.verseannotations.data.datasource.InMemoryNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFile
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import com.quare.bibleplanner.core.verseannotations.fake.FakeNoteDrawingAccount
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseNoteDao
import com.quare.bibleplanner.core.verseannotations.fake.PersistentNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.fake.createNoteDrawingTransfer
import com.quare.bibleplanner.core.verseannotations.fake.drawingFile
import com.quare.bibleplanner.core.verseannotations.fake.drawingText
import com.quare.bibleplanner.core.verseannotations.fake.drawnNoteEntity
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

internal class NoteDrawingTransferPullTest {
    private lateinit var transfer: NoteDrawingTransfer
    private lateinit var account: FakeNoteDrawingAccount
    private lateinit var fileStore: NoteDrawingFileStore
    private lateinit var requests: NoteDrawingSyncRequests

    @Test
    fun `GIVEN a live drawing not on the device WHEN downloading THEN stores the version the row names`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(note("note-1")),
            objects = mapOf("user-1/note-1.json" to drawingText(DRAWN)),
        )

        // When
        val isComplete = transfer.downloadMissing(USER_ID)

        // Then
        assertTrue(isComplete)
        assertEquals(
            expected = listOf(stored("note-1")),
            actual = fileStore.fetchFiles(),
        )
        assertEquals(
            expected = drawingText(DRAWN),
            actual = fileStore.readOrNull(stored("note-1")),
        )
    }

    @Test
    fun `GIVEN nothing missing WHEN downloading THEN is complete without a request`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(
                note("stored"),
                note("pending"),
                note("deleted").copy(isDeleted = true),
                note("typed").copy(drawingUpdatedAtEpochMillis = null),
            ),
            files = listOf(
                stored("stored"),
                stored("pending").copy(status = NoteDrawingFileStatus.PENDING_UPLOAD),
            ),
        )

        // When
        val isComplete = transfer.downloadMissing(USER_ID)

        // Then
        assertTrue(isComplete)
        assertTrue(account.supabase.requests.isEmpty())
    }

    @Test
    fun `GIVEN no object in the account WHEN downloading THEN is not complete`() = runTest {
        // Given
        prepareScenario(notes = listOf(note("note-1")))

        // When
        val isComplete = transfer.downloadMissing(USER_ID)

        // Then
        assertFalse(isComplete)
        assertTrue(fileStore.fetchFiles().isEmpty())
    }

    @Test
    fun `GIVEN another version in the account WHEN downloading THEN throws it away and is not complete`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(note("note-1")),
            objects = mapOf("user-1/note-1.json" to drawingText(DRAWN - 1)),
        )

        // When
        val isComplete = transfer.downloadMissing(USER_ID)

        // Then
        assertFalse(isComplete)
        assertTrue(fileStore.fetchFiles().isEmpty())
    }

    @Test
    fun `GIVEN one download that fails WHEN downloading several THEN the others still arrive`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(note("note-1"), note("note-2"), note("note-3")),
            objects = listOf("note-1", "note-2", "note-3").associate { "user-1/$it.json" to drawingText(DRAWN) },
        )
        account.failingPaths += "user-1/note-1.json"

        // When
        val isComplete = transfer.downloadMissing(USER_ID)

        // Then
        assertFalse(isComplete)
        assertEquals(
            expected = setOf(stored("note-2"), stored("note-3")),
            actual = fileStore.fetchFiles().toSet(),
        )
    }

    @Test
    fun `GIVEN the browser store WHEN downloading THEN brings only the note a screen asked for`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(note("note-1"), note("note-2")),
            objects = listOf("note-1", "note-2").associate { "user-1/$it.json" to drawingText(DRAWN) },
            store = InMemoryNoteDrawingFileStore(),
        )
        requests.addNote("note-2")

        // When
        val isComplete = transfer.downloadMissing(USER_ID)

        // Then
        assertTrue(isComplete)
        assertEquals(
            expected = listOf(stored("note-2")),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN stored versions WHEN deleting the outdated ones THEN keeps only what a live row names`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(note("note-1"), note("deleted").copy(isDeleted = true)),
            files = listOf(
                stored("note-1"),
                stored("note-1").copy(updatedAtEpochMillis = DRAWN - 1),
                stored("deleted"),
                stored("unknown"),
            ),
        )

        // When
        transfer.deleteOutdatedFiles()

        // Then
        assertEquals(
            expected = listOf(stored("note-1")),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN pending files WHEN deleting the outdated ones THEN keeps those whose row is still to be saved`() =
        runTest {
            // Given
            val beingSaved = pending(
                noteId = "note-1",
                updatedAt = DRAWN + 1,
            )
            val ofNewNote = pending(
                noteId = "new",
                updatedAt = DRAWN,
            )
            val replaced = pending(
                noteId = "note-1",
                updatedAt = DRAWN - 1,
            )
            prepareScenario(
                notes = listOf(note("note-1")),
                files = listOf(beingSaved, ofNewNote, replaced),
            )

            // When
            transfer.deleteOutdatedFiles()

            // Then
            assertEquals(
                expected = setOf(beingSaved, ofNewNote),
                actual = fileStore.fetchFiles().toSet(),
            )
        }

    @Test
    fun `GIVEN removal markers WHEN deleting the outdated files THEN keeps them`() = runTest {
        // Given
        val markers = listOf("note-1", "unknown").map { noteId ->
            drawingFile(
                noteId = noteId,
                updatedAt = DRAWN - 1,
                status = NoteDrawingFileStatus.PENDING_REMOVAL,
            )
        }
        prepareScenario(
            notes = listOf(note("note-1")),
            files = markers,
        )

        // When
        transfer.deleteOutdatedFiles()

        // Then
        assertEquals(
            expected = markers,
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN files without a row WHEN a long time passed THEN deletes them and keeps the marker of a known note`() =
        runTest {
            // Given
            val marker = drawingFile(
                noteId = "note-1",
                updatedAt = DRAWN - 1,
                status = NoteDrawingFileStatus.PENDING_REMOVAL,
            )
            prepareScenario(
                notes = listOf(note("note-1")),
                files = listOf(
                    marker,
                    marker.copy(noteId = "unknown"),
                    pending(
                        noteId = "interrupted",
                        updatedAt = DRAWN,
                    ),
                ),
                now = DRAWN + 2.days.inWholeMilliseconds,
            )

            // When
            transfer.deleteOutdatedFiles()

            // Then
            assertEquals(
                expected = listOf(marker),
                actual = fileStore.fetchFiles(),
            )
        }

    private fun note(id: String): VerseNoteEntity = drawnNoteEntity(
        id = id,
        drawingUpdatedAt = DRAWN,
        updatedAt = DRAWN,
    )

    private fun stored(noteId: String): NoteDrawingFile = drawingFile(
        noteId = noteId,
        updatedAt = DRAWN,
        status = NoteDrawingFileStatus.STORED,
    )

    private fun pending(
        noteId: String,
        updatedAt: Long,
    ): NoteDrawingFile = drawingFile(
        noteId = noteId,
        updatedAt = updatedAt,
        status = NoteDrawingFileStatus.PENDING_UPLOAD,
    )

    private suspend fun prepareScenario(
        notes: List<VerseNoteEntity>,
        objects: Map<String, String> = emptyMap(),
        files: List<NoteDrawingFile> = emptyList(),
        store: NoteDrawingFileStore = PersistentNoteDrawingFileStore(),
        now: Long = DRAWN,
    ) {
        account = FakeNoteDrawingAccount(objects = objects)
        requests = NoteDrawingSyncRequests()
        fileStore = store
        files.forEach { file ->
            fileStore.write(
                file = file,
                text = drawingText(file.updatedAtEpochMillis),
            )
        }
        transfer = createNoteDrawingTransfer(
            supabase = account.supabase,
            verseNoteDao = FakeVerseNoteDao(initialNotes = notes),
            fileStore = fileStore,
            requests = requests,
            now = now,
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val DRAWN = 1_000L
    }
}
