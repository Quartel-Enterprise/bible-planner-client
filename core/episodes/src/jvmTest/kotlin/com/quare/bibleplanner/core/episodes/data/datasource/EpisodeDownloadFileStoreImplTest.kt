package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.exception.EpisodeStorageException
import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.files.Path
import kotlinx.io.writeString
import java.io.File
import java.net.URI
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodeDownloadFileStoreImplTest {
    private val tempDirectory: File = Files.createTempDirectory("episode-store").toFile()

    // Why: macOS keeps app files under "Application Support", whose space a file URL must encode.
    private val root = File(tempDirectory, "Application Support/episodes")
    private lateinit var store: EpisodeDownloadFileStoreImpl

    @AfterTest
    fun tearDown() {
        tempDirectory.deleteRecursively()
    }

    @Test
    fun `GIVEN a text WHEN writing it THEN reads it back and leaves no partial file`() = runTest {
        // Given
        prepareScenario()

        // When
        store.writeText(
            relativePath = "podcasts/genesis/01/v1/en/timeline.json",
            text = "{}",
        )

        // Then
        assertEquals("{}", store.readTextOrNull("podcasts/genesis/01/v1/en/timeline.json"))
        assertEquals(
            listOf("timeline.json"),
            File(root, "podcasts/genesis/01/v1/en").list()?.toList(),
        )
    }

    @Test
    fun `GIVEN an existing file WHEN writing it again THEN replaces its content`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "series/genesis.json",
            text = "old",
        )

        // When
        store.writeText(
            relativePath = "series/genesis.json",
            text = "new",
        )

        // Then
        assertEquals("new", store.readTextOrNull("series/genesis.json"))
    }

    @Test
    fun `GIVEN a writer that fails halfway WHEN writing a file THEN rethrows and leaves neither the file nor a part`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val result = runCatching {
                store.writeFile("podcasts/genesis/01/v1/en/audio.m4a") { sink ->
                    sink.writeString("half")
                    throw IOException("connection lost")
                }
            }

            // Then
            assertIs<IOException>(result.exceptionOrNull())
            assertEquals(
                emptyList(),
                File(root, "podcasts/genesis/01/v1/en").list()?.toList(),
            )
        }

    @Test
    fun `GIVEN a file where a folder must go WHEN writing inside it THEN fails as a storage error`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "podcasts",
            text = "not a folder",
        )

        // When
        val result = runCatching {
            store.writeText(
                relativePath = "podcasts/genesis/timeline.json",
                text = "{}",
            )
        }

        // Then
        assertIs<EpisodeStorageException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN no file WHEN reading it THEN returns null`() = runTest {
        // Given
        prepareScenario()

        // When
        val text = store.readTextOrNull("series/genesis.json")

        // Then
        assertNull(text)
    }

    @Test
    fun `GIVEN a written file WHEN checking it THEN has it and not a missing one`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "podcasts/genesis/01/v1/images/lamp.webp",
            text = "img",
        )

        // When
        val hasWritten = store.hasFile("podcasts/genesis/01/v1/images/lamp.webp")
        val hasMissing = store.hasFile("podcasts/genesis/01/v1/images/tents.webp")

        // Then
        assertTrue(hasWritten)
        assertFalse(hasMissing)
    }

    @Test
    fun `GIVEN a folder with nested files WHEN sizing it THEN sums every file inside it`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "podcasts/genesis/01/v1/en/audio.m4a",
            text = "12345",
        )
        store.writeText(
            relativePath = "podcasts/genesis/01/v1/images/lamp.webp",
            text = "123",
        )

        // When
        val folderSize = store.sizeOf("podcasts/genesis/01/v1")
        val fileSize = store.sizeOf("podcasts/genesis/01/v1/en/audio.m4a")

        // Then
        assertEquals(8L, folderSize)
        assertEquals(5L, fileSize)
    }

    @Test
    fun `GIVEN no file WHEN sizing it THEN is 0`() = runTest {
        // Given
        prepareScenario()

        // When
        val size = store.sizeOf("podcasts/genesis/01/v1")

        // Then
        assertEquals(0L, size)
    }

    @Test
    fun `GIVEN a folder with nested files WHEN deleting it THEN removes it all and keeps its siblings`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "podcasts/genesis/01/v1/en/audio.m4a",
            text = "a",
        )
        store.writeText(
            relativePath = "podcasts/genesis/01/v1/images/lamp.webp",
            text = "b",
        )
        store.writeText(
            relativePath = "podcasts/genesis/02/v1/en/audio.m4a",
            text = "c",
        )

        // When
        store.delete("podcasts/genesis/01/v1")

        // Then
        assertFalse(File(root, "podcasts/genesis/01/v1").exists())
        assertTrue(store.hasFile("podcasts/genesis/02/v1/en/audio.m4a"))
    }

    @Test
    fun `GIVEN no file WHEN deleting it THEN does nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = runCatching { store.delete("podcasts/genesis/01/v1") }

        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `GIVEN several downloads WHEN deleting all THEN empties the downloads folder and keeps it`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "podcasts/genesis/01/v1/en/audio.m4a",
            text = "a",
        )
        store.writeText(
            relativePath = "series/genesis.json",
            text = "{}",
        )

        // When
        store.deleteAll()

        // Then
        assertTrue(root.isDirectory)
        assertTrue(root.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `GIVEN a root with a space WHEN building a file URL THEN encodes it so it points at the file`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "podcasts/genesis/01/v1/images/burning bush.webp",
            text = "img",
        )

        // When
        val url = store.toFileUrl("podcasts/genesis/01/v1/images/burning bush.webp")

        // Then
        assertTrue(url.startsWith("file://"), url)
        assertFalse(url.contains(' '), url)
        assertEquals(
            File(root, "podcasts/genesis/01/v1/images/burning bush.webp").canonicalFile,
            File(URI(url)).canonicalFile,
        )
    }

    @Test
    fun `GIVEN a file URL of the store WHEN reading its relative path THEN returns it decoded`() {
        // Given
        prepareScenario()
        val url = store.toFileUrl("podcasts/genesis/01/v1/images/burning bush.webp")

        // When
        val relativePath = store.toRelativePathOrNull(url)

        // Then
        assertEquals("podcasts/genesis/01/v1/images/burning bush.webp", relativePath)
    }

    @Test
    fun `GIVEN a URL outside the store WHEN reading its relative path THEN returns null`() {
        // Given
        prepareScenario()

        // When
        val relativePath = store.toRelativePathOrNull("https://media.test/podcasts/genesis/01/v1/en/audio.m4a")

        // Then
        assertNull(relativePath)
    }

    @Test
    fun `GIVEN a path climbing out of the folder WHEN writing it THEN refuses and writes nothing outside`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = runCatching {
            store.writeText(
                relativePath = "podcasts/../../escaped.txt",
                text = "x",
            )
        }

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
        assertFalse(File(root.parentFile, "escaped.txt").exists())
    }

    @Test
    fun `GIVEN a path climbing out of the folder WHEN reading it THEN refuses`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = runCatching { store.readTextOrNull("../secret.txt") }

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a folder WHEN checking support THEN is supported`() {
        // Given
        prepareScenario()

        // When
        val isSupported = store.isSupported

        // Then
        assertTrue(isSupported)
    }

    @Test
    fun `GIVEN no folder WHEN checking support THEN is not supported`() {
        // Given
        prepareScenario(hasDirectory = false)

        // When
        val isSupported = store.isSupported

        // Then
        assertFalse(isSupported)
    }

    @Test
    fun `GIVEN a folder with files and folders WHEN fetching its children THEN lists their names`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "a/file.txt",
            text = "x",
        )
        store.writeText(
            relativePath = "a/folder/inner.txt",
            text = "y",
        )

        // When
        val children = store.fetchChildren("a")

        // Then
        assertEquals(
            listOf(
                "file.txt",
                "folder",
            ),
            children.sorted(),
        )
    }

    @Test
    fun `GIVEN a missing folder or a file WHEN fetching its children THEN lists none`() = runTest {
        // Given
        prepareScenario()
        store.writeText(
            relativePath = "a/file.txt",
            text = "x",
        )

        // When
        val children = store.fetchChildren("missing") + store.fetchChildren("a/file.txt")

        // Then
        assertTrue(children.isEmpty())
    }

    @Test
    fun `GIVEN partial files left by a killed download WHEN deleting partial files THEN keeps only whole files`() =
        runTest {
            // Given
            prepareScenario()
            store.writeText(
                relativePath = "a/b/audio.m4a",
                text = "x",
            )
            File(root, "a/b/audio2.m4a.part").writeText("cut")
            File(root, "top.part").writeText("cut")

            // When
            store.deletePartialFiles(keptFolders = emptySet())

            // Then
            assertTrue(File(root, "a/b/audio.m4a").exists())
            assertFalse(File(root, "a/b/audio2.m4a.part").exists())
            assertFalse(File(root, "top.part").exists())
        }

    @Test
    fun `GIVEN no kept bytes WHEN writing a resumable file THEN starts at 0 and moves the whole file into place`() =
        runTest {
            // Given
            prepareScenario()
            var offset = -1L

            // When
            store.writeResumableFile("podcasts/genesis/01/v1/en/audio.m4a") { keptBytes, openSink ->
                offset = keptBytes
                openSink(false).writeString("whole")
            }

            // Then
            assertEquals(0L, offset)
            assertEquals("whole", File(root, "podcasts/genesis/01/v1/en/audio.m4a").readText())
            assertEquals(
                listOf("audio.m4a"),
                File(root, "podcasts/genesis/01/v1/en").list()?.toList(),
            )
        }

    @Test
    fun `GIVEN bytes kept by a stopped download WHEN writing it again THEN gets their count as the offset`() = runTest {
        // Given
        prepareScenario()
        keepResumableBytes("abc")
        var offset = -1L

        // When
        store.writeResumableFile(AUDIO_PATH) { keptBytes, openSink ->
            offset = keptBytes
            openSink(true).writeString("def")
        }

        // Then
        assertEquals(3L, offset)
    }

    @Test
    fun `GIVEN bytes kept by a stopped download WHEN appending the rest THEN the file holds both`() = runTest {
        // Given
        prepareScenario()
        keepResumableBytes("abc")

        // When
        store.writeResumableFile(AUDIO_PATH) { _, openSink -> openSink(true).writeString("def") }

        // Then
        assertEquals("abcdef", File(root, AUDIO_PATH).readText())
        assertFalse(File(root, "$AUDIO_PATH.resume").exists())
    }

    @Test
    fun `GIVEN bytes kept by a stopped download WHEN writing from the start THEN replaces them`() = runTest {
        // Given
        prepareScenario()
        keepResumableBytes("abc")

        // When
        store.writeResumableFile(AUDIO_PATH) { _, openSink -> openSink(false).writeString("whole") }

        // Then
        assertEquals("whole", File(root, AUDIO_PATH).readText())
    }

    @Test
    fun `GIVEN a sink opened twice WHEN the second starts over THEN the file holds only the second`() = runTest {
        // Given
        prepareScenario()
        keepResumableBytes("abc")

        // When
        store.writeResumableFile(AUDIO_PATH) { _, openSink ->
            openSink(true).writeString("x")
            openSink(false).writeString("whole")
        }

        // Then
        assertEquals("whole", File(root, AUDIO_PATH).readText())
    }

    @Test
    fun `GIVEN a download stopped halfway WHEN writing a resumable file THEN keeps the bytes and no whole file`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val result = runCatching {
                store.writeResumableFile(AUDIO_PATH) { _, openSink ->
                    openSink(false).writeString("half")
                    throw CancellationException("paused")
                }
            }

            // Then
            assertIs<CancellationException>(result.exceptionOrNull())
            assertEquals("half", File(root, "$AUDIO_PATH.resume").readText())
            assertFalse(File(root, AUDIO_PATH).exists())
        }

    @Test
    fun `GIVEN a connection lost halfway WHEN writing a resumable file THEN rethrows and keeps the bytes`() = runTest {
        // Given
        prepareScenario()
        keepResumableBytes("abc")

        // When
        val result = runCatching {
            store.writeResumableFile(AUDIO_PATH) { _, openSink ->
                openSink(true).writeString("half")
                throw IOException("connection lost")
            }
        }

        // Then
        assertIs<IOException>(result.exceptionOrNull())
        assertEquals("abchalf", File(root, "$AUDIO_PATH.resume").readText())
        assertFalse(File(root, AUDIO_PATH).exists())
    }

    @Test
    fun `GIVEN a disk that fails halfway WHEN writing a resumable file THEN rethrows and keeps no bytes`() = runTest {
        // Given
        prepareScenario()
        keepResumableBytes("abc")

        // When
        val result = runCatching {
            store.writeResumableFile(AUDIO_PATH) { _, openSink ->
                openSink(true).writeString("half")
                throw EpisodeStorageException(IOException("No space left on device"))
            }
        }

        // Then
        assertIs<EpisodeStorageException>(result.exceptionOrNull())
        assertFalse(File(root, "$AUDIO_PATH.resume").exists())
        assertFalse(File(root, AUDIO_PATH).exists())
    }

    @Test
    fun `GIVEN a writer that never opens the file WHEN writing a resumable file THEN fails without a whole file`() =
        runTest {
            // Given
            prepareScenario()

            // When
            val result = runCatching { store.writeResumableFile(AUDIO_PATH) { _, _ -> } }

            // Then
            assertIs<IllegalStateException>(result.exceptionOrNull())
            assertFalse(File(root, AUDIO_PATH).exists())
        }

    @Test
    fun `GIVEN resumable files in and out of kept folders WHEN deleting partial files THEN keeps those inside`() =
        runTest {
            // Given
            prepareScenario()
            File(root, "podcasts/genesis/01/v1/en/audio/").mkdirs()
            File(root, "podcasts/genesis/01/v1/en/audio/a.m4a.resume").writeText("kept")
            File(root, "podcasts/genesis/01/v1/en/b.webp.part").writeText("cut")
            File(root, "podcasts/genesis/01/v1/pt-BR").mkdirs()
            File(root, "podcasts/genesis/01/v1/pt-BR/a.m4a.resume").writeText("orphan")

            // When
            store.deletePartialFiles(keptFolders = setOf("podcasts/genesis/01/v1/en"))

            // Then
            assertTrue(File(root, "podcasts/genesis/01/v1/en/audio/a.m4a.resume").exists())
            assertFalse(File(root, "podcasts/genesis/01/v1/en/b.webp.part").exists())
            assertFalse(File(root, "podcasts/genesis/01/v1/pt-BR/a.m4a.resume").exists())
        }

    private fun keepResumableBytes(text: String) {
        File(root, "$AUDIO_PATH.resume").apply {
            parentFile.mkdirs()
            writeText(text)
        }
    }

    private fun prepareScenario(hasDirectory: Boolean = true) {
        store = EpisodeDownloadFileStoreImpl(
            directory = EpisodeDownloadDirectory(if (hasDirectory) Path(root.absolutePath) else null),
            dispatcher = Dispatchers.Unconfined,
        )
    }

    private companion object {
        const val AUDIO_PATH = "podcasts/genesis/01/v1/en/audio.m4a"
    }
}
