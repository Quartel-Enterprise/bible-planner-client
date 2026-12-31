package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.model.CoverDirectory
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.files.Path
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class FileCoverStoreTest {
    private lateinit var root: File
    private lateinit var store: FileCoverStore

    @BeforeTest
    fun setUp() {
        root = createTempDirectory("covers").toFile()
    }

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `GIVEN a text with accents WHEN writing it THEN reads the same back`() = runTest {
        // Given
        prepareScenario()
        val text = """{"nm":"Gênesis, criação, 創世記"}"""

        // When
        store.writeText(
            path = RUTH,
            text = text,
        )

        // Then
        assertEquals(text, store.readTextOrNull(RUTH))
    }

    @Test
    fun `GIVEN a long text WHEN writing it THEN takes less space and leaves only its own file`() = runTest {
        // Given
        prepareScenario()
        val text = "[0.5,0.5,0.5]".repeat(1_000)

        // When
        store.writeText(
            path = RUTH,
            text = text,
        )

        // Then
        val file = files().single()
        assertTrue(file.length() < text.length / 10, "It takes ${file.length()} bytes")
        assertTrue(file.extension != "part", file.name)
    }

    @Test
    fun `GIVEN a text already there WHEN writing another THEN replaces it`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            path = RUTH,
            text = "old",
        )

        // When
        store.writeText(
            path = RUTH,
            text = "new",
        )

        // Then
        assertEquals("new", store.readTextOrNull(RUTH))
        assertEquals(1, files().size)
    }

    @Test
    fun `GIVEN a text already there WHEN a write fails THEN throws and keeps the old one`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            path = RUTH,
            text = "old",
        )
        prepareScenario(
            compressor = object : CoverTextCompressor by GzipCoverTextCompressor() {
                override fun toCompressedBytes(text: String): ByteArray = throw IOException("No space left on device")
            },
        )

        // When
        val result = runCatching {
            store.writeText(
                path = RUTH,
                text = "new",
            )
        }

        // Then
        assertIs<IOException>(result.exceptionOrNull())
        assertEquals("old", store.readTextOrNull(RUTH))
    }

    @Test
    fun `GIVEN a file that cannot take its place WHEN writing it THEN leaves no part of it behind`() = runTest {
        // Given
        prepareScenario()
        File(root, "$RUTH.z/in the way").mkdirs()

        // When
        val result = runCatching {
            store.writeText(
                path = RUTH,
                text = "new",
            )
        }

        // Then
        assertTrue(result.isFailure)
        assertEquals(emptyList(), files())
    }

    @Test
    fun `GIVEN no file WHEN reading it THEN gives null`() = runTest {
        // Given
        prepareScenario()

        // When
        val text = store.readTextOrNull(RUTH)

        // Then
        assertNull(text)
    }

    @Test
    fun `GIVEN a corrupt file WHEN reading it THEN gives null`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            path = RUTH,
            text = "text",
        )
        files().single().writeText("not compressed")

        // When
        val text = store.readTextOrNull(RUTH)

        // Then
        assertNull(text)
    }

    @Test
    fun `GIVEN two files WHEN deleting one THEN keeps the other`() = runTest {
        // Given
        prepareScenario()
        writeAll(RUTH, STATE)

        // When
        store.delete(RUTH)

        // Then
        assertNull(store.readTextOrNull(RUTH))
        assertEquals(STATE, store.readTextOrNull(STATE))
    }

    @Test
    fun `GIVEN no file WHEN deleting it THEN does nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = runCatching { store.delete(RUTH) }

        // Then
        assertTrue(result.isSuccess, result.toString())
    }

    @Test
    fun `GIVEN several versions WHEN deleting all but one THEN keeps its folder and the files of the root`() = runTest {
        // Given
        prepareScenario()
        writeAll(RUTH, STATE, "v2/index.json", "v2/book-covers/ruth.json", "v1/index.json")

        // When
        store.deleteFoldersExcept("v3")

        // Then
        assertEquals(RUTH, store.readTextOrNull(RUTH))
        assertEquals(STATE, store.readTextOrNull(STATE))
        assertEquals(
            listOf("v3"),
            root
                .listFiles()
                .orEmpty()
                .filter(File::isDirectory)
                .map(File::getName),
        )
    }

    // Why: each file holds its own path.
    private suspend fun writeAll(vararg paths: String) {
        paths.forEach { path ->
            store.writeText(
                path = path,
                text = path,
            )
        }
    }

    private fun files(): List<File> = root.walkTopDown().filter(File::isFile).toList()

    private fun TestScope.prepareScenario(compressor: CoverTextCompressor = GzipCoverTextCompressor()) {
        store = FileCoverStore(
            directory = CoverDirectory(Path(root.path)),
            compressor = compressor,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
    }

    private companion object {
        const val RUTH = "v3/book-covers/ruth.json"
        const val STATE = "state.json"
    }
}
