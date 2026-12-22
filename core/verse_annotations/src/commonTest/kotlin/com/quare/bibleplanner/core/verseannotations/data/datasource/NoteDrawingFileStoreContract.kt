package com.quare.bibleplanner.core.verseannotations.data.datasource

import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import com.quare.bibleplanner.core.verseannotations.fake.drawingFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// What every store does alike; each one's test class creates it and adds what is its own.
internal abstract class NoteDrawingFileStoreContract {
    protected val pending = drawingFile(
        noteId = "0b7c-note_1",
        updatedAt = 10L,
        status = NoteDrawingFileStatus.PENDING_UPLOAD,
    )
    protected val stored = pending.copy(status = NoteDrawingFileStatus.STORED)
    protected val marker = drawingFile(
        noteId = "note-2",
        updatedAt = 20L,
        status = NoteDrawingFileStatus.PENDING_REMOVAL,
    )

    protected abstract fun createStore(): NoteDrawingFileStore

    @Test
    fun `GIVEN an empty store WHEN using it before any write THEN nothing breaks`() = runTest {
        // Given
        val store = createStore()

        // When
        store.delete(pending)
        store.deleteAll()

        // Then
        assertTrue(store.fetchFiles().isEmpty())
        assertNull(store.readOrNull(pending))
    }

    @Test
    fun `GIVEN an empty store WHEN writing files THEN lists them and reads each text`() = runTest {
        // Given
        val store = createStore()

        // When
        store.write(
            file = pending,
            text = "drawing",
        )
        store.write(
            file = marker,
            text = "",
        )

        // Then
        assertEquals(
            expected = setOf(pending, marker),
            actual = store.fetchFiles().toSet(),
        )
        assertEquals(
            expected = listOf("drawing", "", null),
            actual = listOf(pending, marker, stored).map { store.readOrNull(it) },
        )
    }

    @Test
    fun `GIVEN a file WHEN writing it again THEN replaces its text`() = runTest {
        // Given
        val store = createStore()
        store.write(
            file = pending,
            text = "a longer first text",
        )

        // When
        store.write(
            file = pending,
            text = "second",
        )

        // Then
        assertEquals(
            expected = "second",
            actual = store.readOrNull(pending),
        )
        assertEquals(
            expected = listOf(pending),
            actual = store.fetchFiles(),
        )
    }

    @Test
    fun `GIVEN two versions WHEN deleting one THEN keeps the other`() = runTest {
        // Given
        val store = createStore()
        writeAll(store)

        // When
        store.delete(pending)

        // Then
        assertEquals(
            expected = setOf(stored, marker),
            actual = store.fetchFiles().toSet(),
        )
        assertNull(store.readOrNull(pending))
    }

    @Test
    fun `GIVEN files WHEN deleting all THEN none is left`() = runTest {
        // Given
        val store = createStore()
        writeAll(store)

        // When
        store.deleteAll()

        // Then
        assertTrue(store.fetchFiles().isEmpty())
    }

    @Test
    fun `GIVEN a store WHEN its files change THEN each change moves the revision`() = runTest {
        // Given
        val store = createStore()
        val revisions = mutableListOf(store.revision.value)

        // When
        store.write(
            file = pending,
            text = "drawing",
        )
        revisions += store.revision.value
        store.delete(pending)
        revisions += store.revision.value
        store.deleteAll()
        revisions += store.revision.value

        // Then
        assertEquals(
            expected = revisions.distinct(),
            actual = revisions,
        )
    }

    private suspend fun writeAll(store: NoteDrawingFileStore) {
        listOf(pending, stored, marker).forEach { file ->
            store.write(
                file = file,
                text = "drawing",
            )
        }
    }
}
