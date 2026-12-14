package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodePendingDownloadDto
import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

internal class EpisodePendingDownloadStoreTest {
    private val tempDirectory: File = Files.createTempDirectory("episode-pending").toFile()
    private val download = EpisodePendingDownloadDto(
        book = "genesis",
        episode = 1,
        language = "pt-BR",
        basePath = "podcasts/genesis/01/v1",
        startedAtEpochMillis = 1_000L,
    )
    private lateinit var store: EpisodePendingDownloadStore

    @BeforeTest
    fun setUp() {
        store = EpisodePendingDownloadStore(
            fileStore = EpisodeDownloadFileStoreImpl(
                directory = EpisodeDownloadDirectory(Path(tempDirectory.absolutePath)),
                dispatcher = Dispatchers.Unconfined,
            ),
            json = Json { ignoreUnknownKeys = true },
        )
    }

    @AfterTest
    fun tearDown() {
        tempDirectory.deleteRecursively()
    }

    @Test
    fun `GIVEN a saved download WHEN finding it THEN reads it back`() = runTest {
        // Given
        store.upsert(download)

        // When
        val found = store.find(
            book = "genesis",
            episode = 1,
            language = "pt-BR",
        )

        // Then
        assertEquals(download, found)
    }

    @Test
    fun `GIVEN a saved download without its folder yet WHEN saving it with one THEN reads the folder back`() = runTest {
        // Given
        store.upsert(download.copy(basePath = null))

        // When
        store.upsert(download)

        // Then
        assertEquals(listOf(download), store.getAll())
    }

    @Test
    fun `GIVEN no saved download WHEN finding it THEN returns null`() = runTest {
        // Given
        store.upsert(download)

        // When
        val found = store.find(
            book = "genesis",
            episode = 2,
            language = "pt-BR",
        )

        // Then
        assertNull(found)
    }

    @Test
    fun `GIVEN downloads saved in any order WHEN getting all THEN lists them from the oldest`() = runTest {
        // Given
        val newer = download.copy(
            language = "en",
            startedAtEpochMillis = 2_000L,
        )
        store.upsert(newer)
        store.upsert(download)

        // When
        val all = store.getAll()

        // Then
        assertEquals(
            listOf(
                download,
                newer,
            ),
            all,
        )
    }

    @Test
    fun `GIVEN no pending folder WHEN getting all THEN lists none`() = runTest {
        // When
        val all = store.getAll()

        // Then
        assertEquals(emptyList(), all)
    }

    @Test
    fun `GIVEN a file of another kind in the folder WHEN getting all THEN ignores it`() = runTest {
        // Given
        store.upsert(download)
        File(tempDirectory, "pending/notes.txt").writeText("x")

        // When
        val all = store.getAll()

        // Then
        assertEquals(listOf(download), all)
    }

    @Test
    fun `GIVEN an unreadable saved download WHEN getting all THEN ignores it and deletes its file`() = runTest {
        // Given
        store.upsert(download)
        val unreadable = File(tempDirectory, "pending/genesis_2_pt-BR.json").apply { writeText("{cut") }

        // When
        val all = store.getAll()

        // Then
        assertEquals(listOf(download), all)
        assertFalse(unreadable.exists())
    }

    @Test
    fun `GIVEN an unreadable saved download WHEN finding it THEN returns null and deletes its file`() = runTest {
        // Given
        val unreadable = File(tempDirectory, "pending/genesis_1_pt-BR.json").apply {
            parentFile.mkdirs()
            writeText("{cut")
        }

        // When
        val found = store.find(
            book = "genesis",
            episode = 1,
            language = "pt-BR",
        )

        // Then
        assertNull(found)
        assertFalse(unreadable.exists())
    }

    @Test
    fun `GIVEN a saved download WHEN deleting it THEN no longer finds it`() = runTest {
        // Given
        store.upsert(download)

        // When
        store.delete(
            book = "genesis",
            episode = 1,
            language = "pt-BR",
        )

        // Then
        assertEquals(emptyList(), store.getAll())
    }
}
