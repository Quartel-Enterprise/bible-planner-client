package com.quare.bibleplanner.core.verseannotations.data.sync

import com.quare.bibleplanner.core.provider.supabase.testing.FakeRealtime
import com.quare.bibleplanner.core.verseannotations.data.dto.UNKNOWN_DRAWING
import com.quare.bibleplanner.core.verseannotations.data.dto.VerseNoteDto
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import com.quare.bibleplanner.core.verseannotations.fake.FakeNoteDrawingAccount
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseNoteDao
import com.quare.bibleplanner.core.verseannotations.fake.PersistentNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.fake.createNoteDrawingRemoteStore
import com.quare.bibleplanner.core.verseannotations.fake.createNoteDrawingTransfer
import com.quare.bibleplanner.core.verseannotations.fake.drawingFile
import com.quare.bibleplanner.core.verseannotations.fake.drawingText
import com.quare.bibleplanner.core.verseannotations.fake.drawnNoteEntity
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

    @Test
    fun `GIVEN a note whose drawing is unknown WHEN upserting it with others THEN its row leaves the column out`() =
        runTest {
            // Given
            prepareScenario()

            // When
            remoteStore.upsert(
                listOf(
                    dto,
                    dto.copy(
                        id = "note-2",
                        drawingUpdatedAt = UNKNOWN_DRAWING,
                    ),
                ),
            )

            // Then
            val rowsByRequest = account.supabase.requests
                .filter { it.path == ROWS_PATH && it.method == HttpMethod.Post }
                .map { request -> Json.parseToJsonElement(request.body).jsonArray.map { it.jsonObject } }
            assertEquals(
                expected = listOf(listOf("note-1"), listOf("note-2")),
                actual = rowsByRequest.map { rows -> rows.map { it.getValue("id").jsonPrimitive.content } },
            )
            assertEquals(
                expected = listOf(true, false),
                actual = rowsByRequest.map { rows -> "drawing_updated_at" in rows.single() },
            )
        }

    @Test
    fun `GIVEN more notes than an address takes WHEN fetching their states THEN asks in parts`() = runTest {
        // Given
        prepareScenario()
        val noteDrawingRemoteStore = createNoteDrawingRemoteStore(account.supabase)

        // When
        noteDrawingRemoteStore.fetchStates(
            userId = "user-1",
            noteIds = List(120) { index -> "note-$index" },
        )

        // Then
        assertEquals(
            expected = 3,
            actual = account.supabase.requests.count { it.path == ROWS_PATH },
        )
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
