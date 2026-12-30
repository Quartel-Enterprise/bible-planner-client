package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.testing.FakeBibleVersionDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The device reads in NIV and knows NIV and ACF. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveAccountVersionIdUseCaseTest {
    private lateinit var repository: FakeBibleRepository
    private lateinit var versionIds: List<String>

    @Test
    fun `GIVEN an account that never picked a version WHEN observing THEN answers the one of this device`() = runTest {
        // Given
        prepareScenario(syncedVersionId = null)

        // When
        runCurrent()

        // Then
        assertEquals(listOf("NIV"), versionIds)
    }

    @Test
    fun `GIVEN the version of the account WHEN this device moves to it THEN it was the answer all along`() = runTest {
        // Given
        prepareScenario(syncedVersionId = "acf")
        runCurrent()

        // When
        repository.applySyncedVersionId("ACF")
        runCurrent()

        // Then
        assertEquals(listOf("ACF"), versionIds)
    }

    @Test
    fun `GIVEN a version this device does not know WHEN observing THEN answers the one of this device`() = runTest {
        // Given
        prepareScenario(syncedVersionId = "NEW")

        // When
        runCurrent()

        // Then
        assertEquals(listOf("NIV"), versionIds)
    }

    @Test
    fun `GIVEN a device that keeps its downloaded version WHEN observing THEN answers that one`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "ACF",
            selectedVersionStatus = DownloadStatus.DONE,
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf("NIV"), versionIds)
    }

    @Test
    fun `GIVEN the sync off WHEN the account has another version THEN answers the one of this device`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "ACF",
            isSyncEnabled = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf("NIV"), versionIds)
    }

    @Test
    fun `GIVEN the sync off WHEN it is turned on THEN moves on to the version of the account`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "ACF",
            isSyncEnabled = false,
        )
        runCurrent()

        // When
        repository.isSyncEnabled.value = true
        runCurrent()

        // Then
        assertEquals(listOf("NIV", "ACF"), versionIds)
    }

    private fun version(
        id: String,
        status: DownloadStatus,
    ): BibleVersionEntity = BibleVersionEntity(
        id = id,
        status = status,
        totalChapters = 1189,
        contentVersion = "1.0.0",
    )

    private fun TestScope.prepareScenario(
        syncedVersionId: String?,
        selectedVersionStatus: DownloadStatus = DownloadStatus.NOT_STARTED,
        isSyncEnabled: Boolean = true,
    ) {
        repository = FakeBibleRepository(
            bibles = emptyList(),
            selectedVersionId = "NIV",
        )
        repository.syncedVersionId.value = syncedVersionId
        repository.isSyncEnabled.value = isSyncEnabled
        val observeAccountVersionId = ObserveAccountVersionIdUseCase(
            bibleRepository = repository,
            bibleVersionDao = FakeBibleVersionDao(
                listOf(
                    version(
                        id = "NIV",
                        status = selectedVersionStatus,
                    ),
                    version(
                        id = "ACF",
                        status = DownloadStatus.NOT_STARTED,
                    ),
                ),
            ),
        )
        versionIds = mutableListOf<String>().also { collected ->
            backgroundScope.launch { observeAccountVersionId().collect(collected::add) }
        }
    }
}
