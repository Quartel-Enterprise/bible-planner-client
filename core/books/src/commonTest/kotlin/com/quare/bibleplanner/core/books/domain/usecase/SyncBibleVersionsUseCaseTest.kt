package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.VersionModel
import com.quare.bibleplanner.core.books.fake.RecordingBibleVersionDao
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.testing.ThrowingVerseDao
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class SyncBibleVersionsUseCaseTest {
    private lateinit var useCase: SyncBibleVersionsUseCase
    private lateinit var bibleVersionDao: RecordingBibleVersionDao
    private lateinit var verseDao: CountingVerseDao

    @Test
    fun `GIVEN an unknown version WHEN syncing THEN inserts it with its remote content version`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase(listOf(versionModel(version = "1.2.0")))

        // Then
        val inserted = bibleVersionDao.insertedVersions.single()
        assertEquals("ACF", inserted.id)
        assertEquals(DownloadStatus.NOT_STARTED, inserted.status)
        assertEquals(1189, inserted.totalChapters)
        assertEquals("1.2.0", inserted.contentVersion)
    }

    @Test
    fun `GIVEN some versions stored locally WHEN syncing THEN inserts only the missing ones`() = runTest {
        // Given
        prepareScenario(
            existingVersions = listOf(versionEntity(contentVersion = "1.2.0")),
        )

        // When
        useCase(
            listOf(
                versionModel(version = "1.2.0"),
                versionModel(
                    id = "KJV",
                    version = "1.0.0",
                ),
            ),
        )

        // Then
        assertEquals("KJV", bibleVersionDao.insertedVersions.single().id)
    }

    @Test
    fun `GIVEN an up-to-date version WHEN syncing THEN keeps it untouched`() = runTest {
        // Given
        prepareScenario(
            existingVersions = listOf(versionEntity(contentVersion = "1.2.0")),
            downloadedChaptersCount = 1189,
        )

        // When
        useCase(listOf(versionModel(version = "1.2.0")))

        // Then
        assertTrue(bibleVersionDao.insertedVersions.isEmpty())
        assertTrue(bibleVersionDao.updatedVersions.isEmpty())
    }

    @Test
    fun `GIVEN a version with nothing downloaded WHEN syncing THEN adopts the remote content version`() = runTest {
        // Given
        prepareScenario(
            existingVersions = listOf(versionEntity(contentVersion = "1.1.0")),
            downloadedChaptersCount = 0,
        )

        // When
        useCase(listOf(versionModel(version = "1.2.0")))

        // Then
        assertEquals("1.2.0", bibleVersionDao.updatedVersions.single().contentVersion)
    }

    @Test
    fun `GIVEN a whole version downloaded and outdated WHEN syncing THEN keeps the stored content version`() = runTest {
        // Given
        prepareScenario(
            existingVersions = listOf(versionEntity(contentVersion = "1.1.0")),
            downloadedChaptersCount = 1189,
        )

        // When
        useCase(listOf(versionModel(version = "1.2.0")))

        // Then
        assertTrue(bibleVersionDao.updatedVersions.isEmpty())
    }

    @Test
    fun `GIVEN outdated chapters downloaded one by one WHEN syncing THEN drops them and adopts the new content`() =
        runTest {
            // Given
            prepareScenario(
                existingVersions = listOf(
                    versionEntity(
                        contentVersion = "1.1.0",
                        status = DownloadStatus.NOT_STARTED,
                    ),
                ),
                downloadedChaptersCount = 3,
            )

            // When
            useCase(listOf(versionModel(version = "1.2.0")))

            // Then
            assertEquals(listOf("ACF"), verseDao.deletedVersionIds)
            assertEquals("1.2.0", bibleVersionDao.updatedVersions.single().contentVersion)
        }

    @Test
    fun `GIVEN a blank remote content version WHEN syncing THEN keeps the stored content version`() = runTest {
        // Given
        prepareScenario(
            existingVersions = listOf(versionEntity(contentVersion = "1.1.0")),
            downloadedChaptersCount = 1189,
        )

        // When
        useCase(listOf(versionModel(version = "")))

        // Then
        assertTrue(bibleVersionDao.updatedVersions.isEmpty())
    }

    private fun versionModel(
        version: String,
        id: String = "ACF",
    ): VersionModel = VersionModel(
        id = id,
        name = "Almeida Corrigida Fiel",
        version = version,
        language = Language.PORTUGUESE_BRAZIL,
        chapters = 1189,
        size = 8245560,
    )

    private fun versionEntity(
        contentVersion: String,
        status: DownloadStatus = DownloadStatus.DONE,
    ): BibleVersionEntity = BibleVersionEntity(
        id = "ACF",
        status = status,
        totalChapters = 1189,
        contentVersion = contentVersion,
    )

    private fun prepareScenario(
        existingVersions: List<BibleVersionEntity> = emptyList(),
        downloadedChaptersCount: Int = 0,
    ) {
        bibleVersionDao = RecordingBibleVersionDao(existingVersions)
        verseDao = CountingVerseDao(downloadedChaptersCount)
        useCase = SyncBibleVersionsUseCase(
            bibleVersionDao = bibleVersionDao,
            verseDao = verseDao,
        )
    }
}

private class CountingVerseDao(
    private val downloadedChaptersCount: Int,
) : ThrowingVerseDao() {
    val deletedVersionIds = mutableListOf<String>()

    override suspend fun deleteVerseTextsByVersion(versionId: String) {
        deletedVersionIds += versionId
    }

    override suspend fun countChaptersWithVersesByVersion(versionId: String): Int = downloadedChaptersCount
}
