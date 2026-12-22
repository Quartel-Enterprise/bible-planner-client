package com.quare.bibleplanner.core.verseannotations.data.datasource

import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingDirectory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class DiskNoteDrawingFileStoreTest : NoteDrawingFileStoreContract() {
    private lateinit var root: File
    private lateinit var directory: File

    @BeforeTest
    fun setUp() {
        root = createTempDirectory("note-drawings").toFile()
        // Not created here: the store has to cope with a folder that isn't there yet.
        directory = File(root, "app/drawings")
    }

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    override fun createStore(): NoteDrawingFileStore = DiskNoteDrawingFileStore(
        directory = NoteDrawingDirectory(Path(directory.path)),
        dispatcher = Dispatchers.Unconfined,
    )

    @Test
    fun `GIVEN a written drawing WHEN another run of the app reads it THEN it is there`() = runTest {
        // Given
        createStore().write(
            file = pending,
            text = "drawing",
        )

        // When
        val store = createStore()

        // Then
        assertTrue(store.isPersistent)
        assertEquals(
            expected = listOf(pending),
            actual = store.fetchFiles(),
        )
        assertEquals(
            expected = "drawing",
            actual = store.readOrNull(pending),
        )
    }

    @Test
    fun `GIVEN names that are not a drawing WHEN listing the files THEN ignores them`() = runTest {
        // Given
        val store = createStore()
        store.write(
            file = pending,
            text = "drawing",
        )
        listOf(
            ".DS_Store",
            "note-1.json",
            "note-1.soon.pending.json",
            "note-1.10.unknown.json",
            "note-1.10.pending.json.part",
        ).forEach { name -> File(directory, name).writeText("x") }

        // When
        val files = store.fetchFiles()

        // Then
        assertEquals(
            expected = listOf(pending),
            actual = files,
        )
    }

    @Test
    fun `GIVEN a store WHEN writing a drawing THEN leaves no half-written file beside it`() = runTest {
        // Given
        val store = createStore()

        // When
        store.write(
            file = pending,
            text = "drawing",
        )

        // Then
        assertEquals(
            expected = 1,
            actual = directory.list()?.size,
        )
    }

    @Test
    fun `GIVEN a note id with a path in it WHEN writing its drawing THEN refuses to leave the folder`() = runTest {
        // Given
        val store = createStore()

        // When
        val result = runCatching {
            store.write(
                file = pending.copy(noteId = "../escaped"),
                text = "drawing",
            )
        }

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
        assertFalse(root.walkTopDown().any { "escaped" in it.name })
    }

    @Test
    fun `GIVEN a note id unfit for a file name WHEN reading its drawing THEN has none`() = runTest {
        // Given
        val store = createStore()

        // When
        val text = store.readOrNull(pending.copy(noteId = "a.b"))

        // Then
        assertNull(text)
    }
}
