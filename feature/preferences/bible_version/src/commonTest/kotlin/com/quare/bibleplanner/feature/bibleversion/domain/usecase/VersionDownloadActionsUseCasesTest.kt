package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import com.quare.bibleplanner.core.books.testing.FakeBibleVersionDownloaderFacade
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.testing.ThrowingVerseDao
import com.quare.bibleplanner.feature.bibleversion.fake.InMemoryBibleVersionDao
import com.quare.bibleplanner.feature.bibleversion.fake.RecordingDownloadNotifier
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VersionDownloadActionsUseCasesTest {
    private lateinit var bibleVersionDao: InMemoryBibleVersionDao
    private lateinit var notifier: RecordingDownloadNotifier
    private lateinit var downloaderFacade: FakeBibleVersionDownloaderFacade
    private lateinit var deletedVerseTexts: MutableList<String>
    private lateinit var outdatedVersions: MutableList<String>

    @BeforeTest
    fun setUp() {
        bibleVersionDao = InMemoryBibleVersionDao(
            listOf(
                BibleVersionEntity(
                    id = VERSION_ID,
                    status = DownloadStatus.IN_PROGRESS,
                    totalChapters = 1189,
                    contentVersion = "",
                ),
            ),
        )
        notifier = RecordingDownloadNotifier()
        downloaderFacade = FakeBibleVersionDownloaderFacade()
        deletedVerseTexts = mutableListOf()
        outdatedVersions = mutableListOf()
    }

    @Test
    fun `GIVEN a version in progress WHEN pausing it THEN dismisses the notification and marks it paused`() = runTest {
        // Given
        val useCase = PauseBibleVersionDownloadUseCase(
            bibleVersionDao = bibleVersionDao,
            notifier = notifier,
        )

        // When
        useCase(VERSION_ID)

        // Then
        assertEquals(
            expected = listOf("dismiss $VERSION_ID"),
            actual = notifier.calls,
        )
        assertEquals(
            expected = DownloadStatus.PAUSED,
            actual = bibleVersionDao.versions[VERSION_ID]?.status,
        )
    }

    @Test
    fun `GIVEN a downloaded version WHEN updating it THEN keeps its texts and marks it as downloading`() = runTest {
        // Given
        bibleVersionDao.updateStatus(
            id = VERSION_ID,
            status = DownloadStatus.DONE,
        )
        val useCase = UpdateBibleVersionUseCase(
            bibleVersionDao = bibleVersionDao,
            verseDao = RecordingUpdateVerseDao(
                deletedVersions = deletedVerseTexts,
                outdatedVersions = outdatedVersions,
            ),
            notifier = notifier,
            downloaderFacade = downloaderFacade,
        )

        // When
        useCase(VERSION_ID)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = deletedVerseTexts,
        )
        assertEquals(
            expected = listOf(VERSION_ID),
            actual = outdatedVersions,
        )
        assertEquals(
            expected = DownloadStatus.IN_PROGRESS,
            actual = bibleVersionDao.versions[VERSION_ID]?.status,
        )
        assertEquals(
            expected = listOf("download $VERSION_ID"),
            actual = downloaderFacade.calls,
        )
    }

    private companion object {
        const val VERSION_ID = "acf"
    }
}

private class RecordingUpdateVerseDao(
    private val deletedVersions: MutableList<String>,
    private val outdatedVersions: MutableList<String>,
) : ThrowingVerseDao() {
    override suspend fun deleteVerseTextsByVersion(versionId: String) {
        deletedVersions += versionId
    }

    override suspend fun markChaptersOutdated(versionId: String) {
        outdatedVersions += versionId
    }
}
