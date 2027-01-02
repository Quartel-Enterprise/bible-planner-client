package com.quare.bibleplanner.feature.bibleversion.domain.usecase.impl

import com.quare.bibleplanner.core.books.testing.FakeBibleVersionDownloaderFacade
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.testing.FakeBibleVersionDao
import com.quare.bibleplanner.feature.bibleversion.fake.ThrowingBibleVersionDao
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class ResumeInterruptedBibleVersionDownloadsUseCaseTest {
    private lateinit var downloaderFacade: FakeBibleVersionDownloaderFacade
    private lateinit var resumeInterruptedDownloads: ResumeInterruptedBibleVersionDownloadsUseCase

    @Test
    fun `GIVEN two versions cut off WHEN the app opens THEN goes on with both`() = runTest {
        // Given
        prepareScenario(
            bibleVersionDao = FakeBibleVersionDao(
                listOf(
                    version("acf", DownloadStatus.IN_PROGRESS),
                    version("nvi", DownloadStatus.IN_PROGRESS),
                ),
            ),
        )

        // When
        resumeInterruptedDownloads()

        // Then
        assertEquals(listOf("download acf", "download nvi"), downloaderFacade.calls)
    }

    @Test
    fun `GIVEN a version in each status WHEN the app opens THEN only the one cut off goes on`() = runTest {
        // Given
        val versions = DownloadStatus.entries.map { status -> version(status.name, status) }
        val bibleVersionDao = FakeBibleVersionDao(versions)
        prepareScenario(bibleVersionDao = bibleVersionDao)

        // When
        resumeInterruptedDownloads()

        // Then
        assertEquals(listOf("download IN_PROGRESS"), downloaderFacade.calls)
        assertEquals(versions, bibleVersionDao.versions.value)
    }

    @Test
    fun `GIVEN a database that fails to read WHEN the app opens THEN starts nothing and does not throw`() = runTest {
        // Given
        prepareScenario(bibleVersionDao = ThrowingBibleVersionDao())

        // When
        val result = runCatching { resumeInterruptedDownloads() }

        // Then
        assertTrue(result.isSuccess)
        assertEquals(emptyList(), downloaderFacade.calls)
    }

    private fun version(
        id: String,
        status: DownloadStatus,
    ): BibleVersionEntity = BibleVersionEntity(
        id = id,
        status = status,
        totalChapters = 1189,
        contentVersion = "",
    )

    private fun prepareScenario(bibleVersionDao: BibleVersionDao) {
        downloaderFacade = FakeBibleVersionDownloaderFacade()
        resumeInterruptedDownloads = ResumeInterruptedBibleVersionDownloadsUseCase(
            bibleVersionDao = bibleVersionDao,
            downloaderFacade = downloaderFacade,
        )
    }
}
