package com.quare.bibleplanner.core.verseannotations.data.sync

import com.quare.bibleplanner.core.provider.room.entity.VerseNoteEntity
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
import kotlin.test.assertTrue

internal class NoteDrawingTransferPushTest {
    private val pending = file(
        updatedAt = DRAWN,
        status = NoteDrawingFileStatus.PENDING_UPLOAD,
    )
    private val stored = pending.copy(status = NoteDrawingFileStatus.STORED)
    private val marker = file(
        updatedAt = CLEARED,
        status = NoteDrawingFileStatus.PENDING_REMOVAL,
    )
    private val drawnNote = drawnNoteEntity(
        id = NOTE_ID,
        drawingUpdatedAt = DRAWN,
        updatedAt = DRAWN,
    )
    private val clearedNote = drawnNoteEntity(
        id = NOTE_ID,
        drawingUpdatedAt = null,
        updatedAt = CLEARED,
    )
    private val deletedNote = drawnNoteEntity(
        id = NOTE_ID,
        drawingUpdatedAt = DRAWN,
        updatedAt = CLEARED,
        isDeleted = true,
    )
    private lateinit var transfer: NoteDrawingTransfer
    private lateinit var account: FakeNoteDrawingAccount
    private lateinit var dao: FakeVerseNoteDao
    private lateinit var fileStore: NoteDrawingFileStore

    @Test
    fun `GIVEN a pending drawing WHEN uploading THEN replaces the object of the note and becomes stored`() = runTest {
        // Given
        prepareScenario(
            note = drawnNote,
            files = listOf(pending),
            accountUpdatedAt = DRAWN,
        )

        // When
        transfer.uploadPending(USER_ID)

        // Then
        val request = account.storageRequests.single()
        assertEquals(
            expected = mapOf(OBJECT_PATH to drawingText(DRAWN)),
            actual = account.objects,
        )
        assertEquals(
            expected = "true",
            actual = request.headers["x-upsert"],
        )
        assertEquals(
            expected = "application/json",
            actual = request.contentType,
        )
        assertEquals(
            expected = listOf(stored),
            actual = fileStore.fetchFiles(),
        )
        assertEquals(
            expected = drawingText(DRAWN),
            actual = fileStore.readOrNull(stored),
        )
    }

    @Test
    fun `GIVEN a note the account does not have yet WHEN uploading THEN its drawing goes up`() = runTest {
        // Given
        prepareScenario(
            note = drawnNote,
            files = listOf(pending),
            accountUpdatedAt = null,
            objects = emptyMap(),
        )

        // When
        transfer.uploadPending(USER_ID)

        // Then
        assertEquals(
            expected = setOf(OBJECT_PATH),
            actual = account.objects.keys,
        )
    }

    @Test
    fun `GIVEN a newer row in the account WHEN uploading THEN leaves the object and the pending file`() = runTest {
        // Given
        prepareScenario(
            note = drawnNote,
            files = listOf(pending),
            accountUpdatedAt = DRAWN + 1,
        )

        // When
        transfer.uploadPending(USER_ID)

        // Then
        assertNothingChanged(files = listOf(pending))
    }

    @Test
    fun `GIVEN a pending file the row no longer names WHEN uploading THEN does not send it`() = runTest {
        // Given
        prepareScenario(
            note = drawnNote.copy(drawingUpdatedAtEpochMillis = DRAWN + 1),
            files = listOf(pending),
            accountUpdatedAt = DRAWN,
        )

        // When
        transfer.uploadPending(USER_ID)

        // Then
        assertNothingChanged(files = listOf(pending))
    }

    @Test
    fun `GIVEN a pending file of a deleted note WHEN uploading THEN does not send it`() = runTest {
        // Given
        prepareScenario(
            note = deletedNote,
            files = listOf(pending),
            accountUpdatedAt = DRAWN,
        )

        // When
        transfer.uploadPending(USER_ID)

        // Then
        assertNothingChanged(files = listOf(pending))
    }

    @Test
    fun `GIVEN a failing storage WHEN uploading THEN fails and the drawing stays pending`() = runTest {
        // Given
        prepareScenario(
            note = drawnNote,
            files = listOf(pending),
            accountUpdatedAt = DRAWN,
        )
        account.failingPaths += OBJECT_PATH

        // When
        val result = runCatching { transfer.uploadPending(USER_ID) }

        // Then
        assertTrue(result.isFailure)
        assertEquals(
            expected = listOf(pending),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN two pending drawings WHEN the storage refuses the first THEN the other still goes up and it fails`() =
        runTest {
            // Given
            prepareScenario(
                note = drawnNote,
                files = listOf(pending),
                accountUpdatedAt = DRAWN,
                objects = emptyMap(),
            )
            val otherId = "note-2"
            dao.upsertNote(drawnNote.copy(id = otherId))
            fileStore.write(
                file = pending.copy(noteId = otherId),
                text = drawingText(DRAWN),
            )
            account.failingPaths += OBJECT_PATH

            // When
            val result = runCatching { transfer.uploadPending(USER_ID) }

            // Then
            assertTrue(result.isFailure)
            assertEquals(
                expected = setOf("user-1/note-2.json"),
                actual = account.objects.keys,
            )
        }

    @Test
    fun `GIVEN a cleared drawing WHEN removing THEN the object and the marker go`() = runTest {
        // Given
        prepareScenario(
            note = clearedNote,
            files = listOf(marker),
            accountUpdatedAt = CLEARED,
        )

        // When
        transfer.removePending(USER_ID)

        // Then
        assertTrue(account.objects.isEmpty())
        assertTrue(fileStore.fetchFiles().isEmpty())
        assertEquals(
            expected = listOf(clearedNote),
            actual = dao.notes.value,
        )
    }

    @Test
    fun `GIVEN a new drawing since the clear WHEN removing THEN only the marker goes`() = runTest {
        // Given
        prepareScenario(
            note = drawnNote,
            files = listOf(marker, stored),
            accountUpdatedAt = DRAWN,
        )

        // When
        transfer.removePending(USER_ID)

        // Then
        assertNothingChanged(files = listOf(stored))
    }

    @Test
    fun `GIVEN a newer row in the account WHEN removing a cleared drawing THEN leaves its object`() = runTest {
        // Given
        prepareScenario(
            note = clearedNote,
            files = listOf(marker),
            accountUpdatedAt = CLEARED + 1,
        )

        // When
        transfer.removePending(USER_ID)

        // Then
        assertNothingChanged(files = listOf(marker))
    }

    @Test
    fun `GIVEN a failing storage WHEN removing THEN fails and the marker and the row stay as they were`() = runTest {
        // Given
        prepareScenario(
            note = deletedNote,
            files = listOf(marker),
            accountUpdatedAt = CLEARED,
        )
        account.failingPaths += FakeNoteDrawingAccount.BUCKET

        // When
        val result = runCatching { transfer.removePending(USER_ID) }

        // Then
        assertTrue(result.isFailure)
        assertEquals(
            expected = listOf(marker),
            actual = fileStore.fetchFiles(),
        )
        assertEquals(
            expected = listOf(deletedNote),
            actual = dao.notes.value,
        )
    }

    @Test
    fun `GIVEN a deleted note that names a drawing WHEN removing THEN its object goes and its row says so`() = runTest {
        // Given
        prepareScenario(
            note = deletedNote,
            files = emptyList(),
            accountUpdatedAt = CLEARED,
        )

        // When
        transfer.removePending(USER_ID)

        // Then
        assertTrue(account.objects.isEmpty())
        val row = dao.notes.value.single()
        assertEquals(
            expected = null,
            actual = row.drawingUpdatedAtEpochMillis,
        )
        assertTrue(row.isDeleted)
        assertTrue(row.isPendingSync)
        assertTrue(row.updatedAtEpochMillis > CLEARED)
    }

    @Test
    fun `GIVEN a deleted note revived in the account WHEN removing THEN leaves its object and its row`() = runTest {
        // Given
        prepareScenario(
            note = deletedNote,
            files = emptyList(),
            accountUpdatedAt = CLEARED + 1,
        )

        // When
        transfer.removePending(USER_ID)

        // Then
        assertNothingChanged(files = emptyList())
        assertEquals(
            expected = listOf(deletedNote),
            actual = dao.notes.value,
        )
    }

    @Test
    fun `GIVEN nothing pending WHEN uploading and removing THEN sends no request`() = runTest {
        // Given
        prepareScenario(
            note = drawnNote,
            files = listOf(stored),
            accountUpdatedAt = DRAWN,
        )

        // When
        transfer.uploadPending(USER_ID)
        transfer.removePending(USER_ID)

        // Then
        assertTrue(account.supabase.requests.isEmpty())
    }

    private suspend fun assertNothingChanged(files: List<NoteDrawingFile>) {
        assertTrue(account.storageRequests.isEmpty())
        assertEquals(
            expected = mapOf(OBJECT_PATH to PREVIOUS_OBJECT),
            actual = account.objects,
        )
        assertEquals(
            expected = files,
            actual = fileStore.fetchFiles(),
        )
    }

    private fun file(
        updatedAt: Long,
        status: NoteDrawingFileStatus,
    ): NoteDrawingFile = drawingFile(
        noteId = NOTE_ID,
        updatedAt = updatedAt,
        status = status,
    )

    private suspend fun prepareScenario(
        note: VerseNoteEntity,
        files: List<NoteDrawingFile>,
        accountUpdatedAt: Long?,
        objects: Map<String, String> = mapOf(OBJECT_PATH to PREVIOUS_OBJECT),
    ) {
        account = FakeNoteDrawingAccount(
            noteUpdatedAtById = accountUpdatedAt?.let { mapOf(NOTE_ID to it) }.orEmpty(),
            objects = objects,
        )
        dao = FakeVerseNoteDao(initialNotes = listOf(note))
        fileStore = PersistentNoteDrawingFileStore()
        files.forEach { file ->
            fileStore.write(
                file = file,
                text = drawingText(file.updatedAtEpochMillis),
            )
        }
        transfer = createNoteDrawingTransfer(
            supabase = account.supabase,
            verseNoteDao = dao,
            fileStore = fileStore,
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val NOTE_ID = "note-1"
        const val OBJECT_PATH = "user-1/note-1.json"
        const val PREVIOUS_OBJECT = "previous object"
        const val DRAWN = 1_000L
        const val CLEARED = 2_000L
    }
}
