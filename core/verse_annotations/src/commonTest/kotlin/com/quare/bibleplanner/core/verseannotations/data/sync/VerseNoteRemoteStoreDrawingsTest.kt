package com.quare.bibleplanner.core.verseannotations.data.sync

import com.quare.bibleplanner.core.provider.supabase.testing.FakeRealtime
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseNoteDto
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import com.quare.bibleplanner.core.verseannotations.fake.FakeNoteDrawingAccount
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseNoteDao
import com.quare.bibleplanner.core.verseannotations.fake.PersistentNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.fake.createNoteDrawingTransfer
import com.quare.bibleplanner.core.verseannotations.fake.drawingFile
import com.quare.bibleplanner.core.verseannotations.fake.drawingText
import com.quare.bibleplanner.core.verseannotations.fake.drawnNoteEntity
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class VerseNoteRemoteStoreDrawingsTest {
    private val dto = VerseNoteDto(
        userId = "user-1",
        id = "note-1",
        bibleVersionId = "ACF",
        bookId = "JHN",
        chapterNumber = 3,
        verseNumbers = listOf(16),
        text = "",
        drawingUpdatedAt = "1970-01-01T00:00:01Z",
        isDeleted = false,
        updatedAt = "1970-01-01T00:00:01Z",
    )
    private lateinit var remoteStore: VerseNoteRemoteStore
    private lateinit var account: FakeNoteDrawingAccount

    @Test
    fun `GIVEN a note with a pending drawing WHEN upserting it THEN the drawing goes up before the row`() = runTest {
        // Given
        prepareScenario()

        // When
        remoteStore.upsert(listOf(dto.copy(drawingUpdatedAt = null), dto))

        // Then
        assertEquals(
            expected = setOf(OBJECT_PATH),
            actual = account.objects.keys,
        )
        val paths = account.supabase.requests.map { it.path }
        assertEquals(
            expected = ROWS_PATH,
            actual = paths.last(),
        )
        assertTrue(paths.dropLast(1).any { it.endsWith(OBJECT_PATH) })
    }

    @Test
    fun `GIVEN a drawing that fails to go up WHEN upserting its note THEN the row still goes`() = runTest {
        // Given
        prepareScenario()
        account.failingPaths += OBJECT_PATH

        // When
        remoteStore.upsert(listOf(dto))

        // Then
        val request = account.supabase.requests.last()
        assertEquals(
            expected = ROWS_PATH,
            actual = request.path,
        )
        assertEquals(
            expected = listOf(dto),
            actual = Json.decodeFromString<List<VerseNoteDto>>(request.body),
        )
        assertTrue(account.objects.isEmpty())
    }

    private suspend fun prepareScenario() {
        account = FakeNoteDrawingAccount()
        val fileStore = PersistentNoteDrawingFileStore()
        fileStore.write(
            file = drawingFile(
                noteId = "note-1",
                updatedAt = DRAWN,
                status = NoteDrawingFileStatus.PENDING_UPLOAD,
            ),
            text = drawingText(DRAWN),
        )
        remoteStore = VerseNoteRemoteStore(
            supabaseClient = account.supabase.client,
            realtime = FakeRealtime(actions = emptyFlow()),
            noteDrawingTransfer = createNoteDrawingTransfer(
                supabase = account.supabase,
                verseNoteDao = FakeVerseNoteDao(
                    initialNotes = listOf(
                        drawnNoteEntity(
                            id = "note-1",
                            drawingUpdatedAt = DRAWN,
                            updatedAt = DRAWN,
                        ),
                    ),
                ),
                fileStore = fileStore,
            ),
        )
    }

    private companion object {
        const val DRAWN = 1_000L
        const val OBJECT_PATH = "user-1/note-1.json"
        const val ROWS_PATH = "/rest/v1/verse_notes"
    }
}
