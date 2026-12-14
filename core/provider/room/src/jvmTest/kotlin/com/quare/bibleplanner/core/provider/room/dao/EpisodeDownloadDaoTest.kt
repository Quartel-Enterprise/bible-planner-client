package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.EpisodeDownloadEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeDownloadDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: EpisodeDownloadDao

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
        dao = database.episodeDownloadDao()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN two downloads WHEN observing them THEN lists the latest first`() = runTest {
        // Given
        val older = download(
            episode = 0,
            downloadedAt = OLDER,
        )
        val newer = download(
            episode = 1,
            downloadedAt = NEWER,
        )
        dao.upsert(older)
        dao.upsert(newer)

        // When
        val rows = dao.observeAll().first()

        // Then
        assertEquals(
            listOf(
                newer,
                older,
            ),
            rows,
        )
    }

    @Test
    fun `GIVEN a download WHEN downloading the same episode and language again THEN replaces its row`() = runTest {
        // Given
        dao.upsert(download(sizeBytes = 10))
        val replacement = download(sizeBytes = 20)

        // When
        dao.upsert(replacement)

        // Then
        assertEquals(listOf(replacement), dao.getAll())
    }

    @Test
    fun `GIVEN one episode in two languages WHEN counting its folder THEN counts both`() = runTest {
        // Given
        dao.upsert(download(language = "en"))
        dao.upsert(download(language = "pt-BR"))

        // When
        val count = dao.countWithBasePath(BASE_PATH)

        // Then
        assertEquals(2, count)
    }

    @Test
    fun `GIVEN two languages of one episode WHEN deleting one THEN keeps the other`() = runTest {
        // Given
        val english = download(language = "en")
        dao.upsert(english)
        dao.upsert(download(language = "pt-BR"))

        // When
        dao.delete(
            book = BOOK,
            episode = 1,
            language = "pt-BR",
        )

        // Then
        assertEquals(listOf(english), dao.getAll())
    }

    @Test
    fun `GIVEN downloads WHEN deleting all THEN finds none`() = runTest {
        // Given
        dao.upsert(download(episode = 0))
        dao.upsert(download(episode = 1))

        // When
        dao.deleteAll()

        // Then
        assertNull(
            dao.find(
                book = BOOK,
                episode = 1,
                language = "en",
            ),
        )
    }

    private fun download(
        episode: Int = 1,
        language: String = "en",
        sizeBytes: Long = 1_000,
        downloadedAt: Long = OLDER,
    ): EpisodeDownloadEntity = EpisodeDownloadEntity(
        book = BOOK,
        episode = episode,
        language = language,
        version = 1,
        basePath = BASE_PATH,
        sizeBytes = sizeBytes,
        downloadedAtEpochMillis = downloadedAt,
    )

    private companion object {
        const val BOOK = "genesis"
        const val BASE_PATH = "podcasts/genesis/01/v1"
        const val OLDER = 1_000L
        const val NEWER = 2_000L
    }
}
