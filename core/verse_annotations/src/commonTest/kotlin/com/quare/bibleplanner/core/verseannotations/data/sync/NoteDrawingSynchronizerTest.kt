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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class NoteDrawingSynchronizerTest {
    private val pending = file(NoteDrawingFileStatus.PENDING_UPLOAD)
    private val stored = file(NoteDrawingFileStatus.STORED)
    private val drawnNote = drawnNoteEntity(
        id = NOTE_ID,
        drawingUpdatedAt = DRAWN,
        updatedAt = DRAWN,
    )
    private val isOnline = MutableStateFlow(true)
    private var userId: String? = USER_ID
    private lateinit var synchronizer: NoteDrawingSynchronizer
    private lateinit var account: FakeNoteDrawingAccount
    private lateinit var dao: FakeVerseNoteDao
    private lateinit var fileStore: NoteDrawingFileStore
    private lateinit var requests: NoteDrawingSyncRequests

    @Test
    fun `GIVEN no connection WHEN running the loop THEN sends nothing until it is back`() = runTest {
        // Given
        prepareScenario(files = listOf(pending))
        isOnline.value = false
        runPushLoop()
        val requestsWhileOffline = account.supabase.requests.size

        // When
        isOnline.value = true
        runCurrent()

        // Then
        assertEquals(
            expected = 0,
            actual = requestsWhileOffline,
        )
        assertEquals(
            expected = listOf(stored),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN nobody logged in WHEN running the loop and flushing THEN sends nothing`() = runTest {
        // Given
        prepareScenario(files = listOf(pending))
        userId = null

        // When
        runPushLoop()
        synchronizer.pushPendingOnce()
        advanceTimeBy(5.minutes)

        // Then
        assertTrue(account.supabase.requests.isEmpty())
        assertEquals(
            expected = listOf(pending),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN a connection WHEN running the loop THEN uploads downloads and drops what is outdated`() = runTest {
        // Given
        val other = drawnNote.copy(id = "note-2")
        prepareScenario(
            notes = listOf(drawnNote, other),
            files = listOf(pending, stored.copy(updatedAtEpochMillis = DRAWN - 1)),
            objects = mapOf("user-1/note-2.json" to drawingText(DRAWN)),
        )

        // When
        runPushLoop()

        // Then
        assertEquals(
            expected = setOf(stored, stored.copy(noteId = "note-2")),
            actual = fileStore.fetchFiles().toSet(),
        )
        assertEquals(
            expected = setOf(OBJECT_PATH, "user-1/note-2.json"),
            actual = account.objects.keys,
        )
    }

    @Test
    fun `GIVEN a settled loop WHEN a drawing is cleared THEN removes its object`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(drawnNote.copy(drawingUpdatedAtEpochMillis = null)),
            files = emptyList(),
            objects = mapOf(OBJECT_PATH to drawingText(DRAWN)),
        )
        runPushLoop()

        // When
        fileStore.write(
            file = file(NoteDrawingFileStatus.PENDING_REMOVAL),
            text = "",
        )
        requests.requestRemoval()
        runCurrent()

        // Then
        assertTrue(account.objects.isEmpty())
        assertTrue(fileStore.fetchFiles().isEmpty())
    }

    @Test
    fun `GIVEN a failing upload WHEN running the loop THEN retries further and further apart until it works`() =
        runTest {
            // Given
            prepareScenario(files = listOf(pending))
            account.failingPaths += OBJECT_PATH
            val attemptTimes = mutableListOf<Long>()
            account.onStorageRequest = { attemptTimes += currentTime }
            runPushLoop()
            advanceTimeBy(5.minutes)

            // When
            account.failingPaths.clear()
            advanceTimeBy(5.minutes)

            // Then
            val gaps = attemptTimes.zipWithNext { before, after -> after - before }
            assertTrue(gaps.size > 3)
            assertTrue(gaps.first() > 0)
            assertTrue(gaps[1] > gaps[0] && gaps[2] > gaps[1])
            assertEquals(
                expected = gaps.sorted(),
                actual = gaps,
            )
            assertEquals(
                expected = listOf(stored),
                actual = fileStore.fetchFiles(),
            )
        }

    @Test
    fun `GIVEN a drawing the account does not have WHEN running the loop THEN gives up after a few tries`() = runTest {
        // Given
        prepareScenario(files = emptyList())
        runPushLoop()
        advanceTimeBy(1.hours)
        val attempts = account.storageRequests.size

        // When
        advanceTimeBy(5.hours)

        // Then
        assertTrue(attempts in 2..10)
        assertEquals(
            expected = attempts,
            actual = account.storageRequests.size,
        )
    }

    @Test
    fun `GIVEN a loop that gave up WHEN a screen asks for the drawing THEN tries again`() = runTest {
        // Given
        prepareScenario(files = emptyList())
        runPushLoop()
        advanceTimeBy(1.hours)
        account.objects[OBJECT_PATH] = drawingText(DRAWN)

        // When
        requests.addNote(NOTE_ID)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(stored),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN a drawing asked for that never came WHEN a screen asks again THEN tries again`() = runTest {
        // Given
        prepareScenario(files = emptyList())
        requests.addNote(NOTE_ID)
        runPushLoop()
        advanceTimeBy(1.hours)
        account.objects[OBJECT_PATH] = drawingText(DRAWN)

        // When
        requests.addNote(NOTE_ID)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(stored),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN a drawing going up WHEN a screen asks for another THEN goes up only once`() = runTest {
        // Given
        prepareScenario(files = listOf(pending))
        account.onStorageRequest = { requests.addNote("note-2") }

        // When
        runPushLoop()
        advanceTimeBy(1.hours)

        // Then
        assertEquals(
            expected = 1,
            actual = account.storageRequests.size,
        )
        assertEquals(
            expected = listOf(stored),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN a failing upload WHEN flushing before a logout THEN fails and keeps the drawing`() = runTest {
        // Given
        prepareScenario(files = listOf(pending))
        account.failingPaths += OBJECT_PATH

        // When
        val result = runCatching { synchronizer.pushPendingOnce() }

        // Then
        assertTrue(result.isFailure)
        assertEquals(
            expected = listOf(pending),
            actual = fileStore.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN a pending drawing and a deleted note WHEN flushing THEN uploads one and removes the other`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(
                drawnNote,
                drawnNote.copy(
                    id = "deleted",
                    isDeleted = true,
                ),
            ),
            files = listOf(pending),
            objects = mapOf("user-1/deleted.json" to "drawing"),
        )

        // When
        synchronizer.pushPendingOnce()

        // Then
        assertEquals(
            expected = setOf(OBJECT_PATH),
            actual = account.objects.keys,
        )
    }

    @Test
    fun `GIVEN a failing upload and a deleted note WHEN flushing THEN still removes the drawing and fails`() = runTest {
        // Given
        prepareScenario(
            notes = listOf(
                drawnNote,
                drawnNote.copy(
                    id = "deleted",
                    isDeleted = true,
                ),
            ),
            files = listOf(pending),
            objects = mapOf("user-1/deleted.json" to "drawing"),
        )
        account.failingPaths += OBJECT_PATH

        // When
        val result = runCatching { synchronizer.pushPendingOnce() }

        // Then
        assertTrue(result.isFailure)
        assertTrue(account.objects.isEmpty())
    }

    @Test
    fun `GIVEN files of every kind WHEN clearing the local data THEN deletes them all`() = runTest {
        // Given
        prepareScenario(files = listOf(pending, stored, file(NoteDrawingFileStatus.PENDING_REMOVAL)))
        requests.addNote(NOTE_ID)

        // When
        synchronizer.clearLocal()

        // Then
        assertTrue(fileStore.fetchFiles().isEmpty())
        assertTrue(requests.noteIds.value.isEmpty())
    }

    @Test
    fun `GIVEN a pending drawing WHEN seeding and pulling a snapshot THEN leaves everything as it is`() = runTest {
        // Given
        prepareScenario(files = listOf(pending))

        // When
        synchronizer.seed(now = 5_000L)
        synchronizer.fetchSnapshot().apply { block -> block() }

        // Then
        assertEquals(
            expected = listOf(pending),
            actual = fileStore.fetchFiles(),
        )
        assertEquals(
            expected = listOf(drawnNote),
            actual = dao.notes.value,
        )
        assertTrue(account.supabase.requests.isEmpty())
    }

    private fun TestScope.runPushLoop() {
        backgroundScope.launch { synchronizer.runPushLoop() }
        runCurrent()
    }

    private fun file(status: NoteDrawingFileStatus): NoteDrawingFile = drawingFile(
        noteId = NOTE_ID,
        updatedAt = DRAWN,
        status = status,
    )

    private suspend fun prepareScenario(
        files: List<NoteDrawingFile>,
        notes: List<VerseNoteEntity> = listOf(drawnNote),
        objects: Map<String, String> = emptyMap(),
    ) {
        account = FakeNoteDrawingAccount(objects = objects)
        dao = FakeVerseNoteDao(initialNotes = notes)
        requests = NoteDrawingSyncRequests()
        fileStore = PersistentNoteDrawingFileStore()
        files.forEach { file ->
            fileStore.write(
                file = file,
                text = drawingText(file.updatedAtEpochMillis),
            )
        }
        synchronizer = NoteDrawingSynchronizer(
            verseNoteDao = dao,
            fileStore = fileStore,
            transfer = createNoteDrawingTransfer(
                supabase = account.supabase,
                verseNoteDao = dao,
                fileStore = fileStore,
                requests = requests,
            ),
            requests = requests,
            networkConnectivityObserver = { isOnline },
            getAuthenticatedUserId = { userId },
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val NOTE_ID = "note-1"
        const val OBJECT_PATH = "user-1/note-1.json"
        const val DRAWN = 1_000L
    }
}
