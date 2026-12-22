package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.provider.room.entity.UNKNOWN_DRAWING_UPDATED_AT
import com.quare.bibleplanner.core.verseannotations.data.datasource.InMemoryNoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteDrawingCodec
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteStrokeMapper
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFile
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingSyncRequests
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.fake.FakeVerseNoteDao
import com.quare.bibleplanner.core.verseannotations.fake.drawingFile
import com.quare.bibleplanner.core.verseannotations.fake.drawingText
import com.quare.bibleplanner.core.verseannotations.fake.drawnNoteEntity
import com.quare.bibleplanner.core.verseannotations.fake.noteDrawing
import com.quare.bibleplanner.core.verseannotations.fake.penStroke
import com.quare.bibleplanner.core.verseannotations.fake.strokePoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class NoteDrawingRepositoryImplTest {
    private lateinit var repository: NoteDrawingRepositoryImpl
    private lateinit var fileStore: InMemoryNoteDrawingFileStore
    private lateinit var requests: NoteDrawingSyncRequests

    @Test
    fun `GIVEN a note without a drawing WHEN observing it THEN there is none`() = runTest {
        // Given
        prepareScenario(drawingUpdatedAt = null)

        // When
        val content = repository.observeDrawing(NOTE_ID).first()

        // Then
        assertEquals(
            expected = emptyContent(NoteDrawingStatus.NONE),
            actual = content,
        )
    }

    @Test
    fun `GIVEN a note whose drawing is unknown WHEN observing it with an account THEN can not be drawn over`() =
        runTest {
            // Given
            prepareScenario(drawingUpdatedAt = UNKNOWN_DRAWING_UPDATED_AT)

            // When
            val content = repository.observeDrawing(NOTE_ID).first()

            // Then
            assertEquals(
                expected = emptyContent(NoteDrawingStatus.NOT_DOWNLOADED),
                actual = content,
            )
        }

    @Test
    fun `GIVEN a note whose drawing is unknown WHEN observing it signed out THEN there is none`() = runTest {
        // Given
        prepareScenario(
            drawingUpdatedAt = UNKNOWN_DRAWING_UPDATED_AT,
            isSignedOut = true,
        )

        // When
        val content = repository.observeDrawing(NOTE_ID).first()

        // Then
        assertEquals(
            expected = emptyContent(NoteDrawingStatus.NONE),
            actual = content,
        )
    }

    @Test
    fun `GIVEN only another version on the device WHEN observing THEN is not downloaded and asks for it`() = runTest {
        // Given
        prepareScenario(
            drawingUpdatedAt = CURRENT,
            files = mapOf(stored(PREVIOUS) to drawingText(PREVIOUS)),
        )

        // When
        val content = repository.observeDrawing(NOTE_ID).first()

        // Then
        assertEquals(
            expected = emptyContent(NoteDrawingStatus.NOT_DOWNLOADED),
            actual = content,
        )
        assertEquals(
            expected = setOf(NOTE_ID),
            actual = requests.noteIds.value,
        )
    }

    @Test
    fun `GIVEN an observed note WHEN its file arrives THEN becomes ready`() = runTest {
        // Given
        prepareScenario(drawingUpdatedAt = CURRENT)
        val contents = mutableListOf<NoteDrawingContent>()
        backgroundScope.launch { repository.observeDrawing(NOTE_ID).collect { contents += it } }
        runCurrent()

        // When
        fileStore.write(
            file = stored(CURRENT),
            text = drawingText(CURRENT),
        )
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                emptyContent(NoteDrawingStatus.NOT_DOWNLOADED),
                NoteDrawingContent(
                    drawingStatus = NoteDrawingStatus.READY,
                    drawing = noteDrawing(),
                ),
            ),
            actual = contents,
        )
    }

    @Test
    fun `GIVEN a file of a newer app WHEN observing it THEN is unsupported`() = runTest {
        // Given
        prepareScenario(
            drawingUpdatedAt = CURRENT,
            files = mapOf(stored(CURRENT) to """{"version":9,"updated_at":$CURRENT}"""),
        )

        // When
        val content = repository.observeDrawing(NOTE_ID).first()

        // Then
        assertEquals(
            expected = emptyContent(NoteDrawingStatus.UNSUPPORTED),
            actual = content,
        )
    }

    @Test
    fun `GIVEN a drawing WHEN saving it THEN waits to go up and is ready to show`() = runTest {
        // Given
        prepareScenario(drawingUpdatedAt = CURRENT)

        // When
        val isSaved = repository.save(
            noteId = NOTE_ID,
            drawing = noteDrawing(),
            drawingUpdatedAtEpochMillis = CURRENT,
        )

        // Then
        assertTrue(isSaved)
        assertEquals(
            expected = listOf(pending(CURRENT)),
            actual = fileStore.fetchFiles(),
        )
        assertEquals(
            expected = NoteDrawingContent(
                drawingStatus = NoteDrawingStatus.READY,
                drawing = noteDrawing(),
            ),
            actual = repository.observeDrawing(NOTE_ID).first(),
        )
    }

    @Test
    fun `GIVEN a drawing over one megabyte WHEN saving it THEN refuses it and writes nothing`() = runTest {
        // Given
        prepareScenario(drawingUpdatedAt = null)
        val points = List(80_000) { index ->
            strokePoint(
                positionX = if (index % 2 == 0) 0.0 else 9_999.99,
                positionY = if (index % 2 == 0) 0.0 else 9_999.99,
            )
        }

        // When
        val isSaved = repository.save(
            noteId = NOTE_ID,
            drawing = noteDrawing(listOf(penStroke(points))),
            drawingUpdatedAtEpochMillis = CURRENT,
        )

        // Then
        assertFalse(isSaved)
        assertTrue(fileStore.fetchFiles().isEmpty())
    }

    @Test
    fun `GIVEN drawings of two notes WHEN clearing one THEN only leaves its removal marker and wakes the sync`() =
        runTest {
            // Given
            val otherFile = stored(PREVIOUS).copy(noteId = "other")
            prepareScenario(
                drawingUpdatedAt = null,
                files = listOf(stored(PREVIOUS), pending(CURRENT), otherFile).associateWith { "text" },
            )

            // When
            repository.clear(
                noteId = NOTE_ID,
                clearedAtEpochMillis = CLEARED,
            )

            // Then
            assertEquals(
                expected = setOf(
                    drawingFile(
                        noteId = NOTE_ID,
                        updatedAt = CLEARED,
                        status = NoteDrawingFileStatus.PENDING_REMOVAL,
                    ),
                    otherFile,
                ),
                actual = fileStore.fetchFiles().toSet(),
            )
            assertEquals(
                expected = 1,
                actual = requests.removalCount.value,
            )
        }

    @Test
    fun `GIVEN two versions and a marker WHEN deleting all but one version THEN keeps it and the marker`() = runTest {
        // Given
        val marker = drawingFile(
            noteId = NOTE_ID,
            updatedAt = PREVIOUS,
            status = NoteDrawingFileStatus.PENDING_REMOVAL,
        )
        prepareScenario(
            drawingUpdatedAt = CURRENT,
            files = listOf(stored(PREVIOUS), pending(CURRENT), marker).associateWith { "text" },
        )

        // When
        repository.deleteFiles(
            noteId = NOTE_ID,
            keptDrawingUpdatedAtEpochMillis = CURRENT,
        )

        // Then
        assertEquals(
            expected = setOf(pending(CURRENT), marker),
            actual = fileStore.fetchFiles().toSet(),
        )
    }

    private fun emptyContent(status: NoteDrawingStatus): NoteDrawingContent = NoteDrawingContent(
        drawingStatus = status,
        drawing = null,
    )

    private fun stored(updatedAt: Long): NoteDrawingFile = drawingFile(
        noteId = NOTE_ID,
        updatedAt = updatedAt,
        status = NoteDrawingFileStatus.STORED,
    )

    private fun pending(updatedAt: Long): NoteDrawingFile = drawingFile(
        noteId = NOTE_ID,
        updatedAt = updatedAt,
        status = NoteDrawingFileStatus.PENDING_UPLOAD,
    )

    private suspend fun TestScope.prepareScenario(
        drawingUpdatedAt: Long?,
        files: Map<NoteDrawingFile, String> = emptyMap(),
        isSignedOut: Boolean = false,
    ) {
        requests = NoteDrawingSyncRequests()
        fileStore = InMemoryNoteDrawingFileStore()
        files.forEach { (file, text) ->
            fileStore.write(
                file = file,
                text = text,
            )
        }
        repository = NoteDrawingRepositoryImpl(
            verseNoteDao = FakeVerseNoteDao(
                initialNotes = listOf(
                    drawnNoteEntity(
                        id = NOTE_ID,
                        drawingUpdatedAt = drawingUpdatedAt,
                        updatedAt = CURRENT,
                    ),
                ),
            ),
            fileStore = fileStore,
            codec = NoteDrawingCodec(NoteStrokeMapper()),
            requests = requests,
            isSignedOut = { isSignedOut },
            dispatcher = StandardTestDispatcher(testScheduler),
        )
    }

    private companion object {
        const val NOTE_ID = "note-1"
        const val PREVIOUS = 100L
        const val CURRENT = 200L
        const val CLEARED = 300L
    }
}
