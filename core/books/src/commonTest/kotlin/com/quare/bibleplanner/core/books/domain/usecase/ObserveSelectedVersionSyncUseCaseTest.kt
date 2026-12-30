package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.fake.ThrowingBibleVersionDao
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.testing.FakeBibleVersionDao
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

internal class ObserveSelectedVersionSyncUseCaseTest {
    private val rowsArrivalTime = 2.seconds
    private lateinit var repository: FakeBibleRepository
    private lateinit var bibleVersionDao: FakeBibleVersionDao

    @Test
    fun `GIVEN no synced version WHEN the sync starts THEN offers the pick of this device once and applies nothing`() =
        runTest {
            // Given
            prepareScenario(syncedVersionId = null)

            // When
            startSync()

            // Then
            assertEquals(1, repository.syncedVersionSeeds)
            assertEquals(emptyList(), repository.appliedVersionIds)
        }

    @Test
    fun `GIVEN a synced version WHEN a sign-out wipes it THEN offers the pick of this device again`() = runTest {
        // Given
        prepareScenario(syncedVersionId = "WEB")
        startSync()
        val seedsBefore = repository.syncedVersionSeeds

        // When
        receive(null)

        // Then
        assertEquals(0 to 1, seedsBefore to repository.syncedVersionSeeds)
        assertEquals("WEB", repository.selectedVersionId.value)
    }

    @Test
    fun `GIVEN the synced version is the selected one in another case WHEN the sync starts THEN does nothing`() =
        runTest {
            // Given
            prepareScenario(syncedVersionId = "web")

            // When
            startSync()

            // Then
            assertEquals(emptyList(), repository.appliedVersionIds)
            assertEquals(emptyList(), repository.selectedVersionIds)
            assertEquals(0, repository.syncedVersionSeeds)
            assertEquals(0, bibleVersionDao.versions.subscriptionCount.value)
        }

    @Test
    fun `GIVEN the arriving version downloaded here WHEN it arrives THEN selects it on this device only`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "WEB",
            arrivingStatus = DownloadStatus.DONE,
        )
        startSync()

        // When
        receive("KJV")

        // Then
        assertEquals(listOf("KJV"), repository.appliedVersionIds)
        assertEquals("KJV", repository.selectedVersionId.value)
        assertEquals(emptyList(), repository.selectedVersionIds)
    }

    @Test
    fun `GIVEN the current version downloaded WHEN one not downloaded arrives THEN keeps the current`() = runTest {
        // Given
        prepareScenario(syncedVersionId = "WEB")
        startSync()

        // When
        receive("KJV")

        // Then
        assertEquals("WEB", repository.selectedVersionId.value)
    }

    @Test
    fun `GIVEN the current version downloaded WHEN one still downloading arrives THEN keeps the current`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "WEB",
            arrivingStatus = DownloadStatus.IN_PROGRESS,
        )
        startSync()

        // When
        receive("KJV")

        // Then
        assertEquals("WEB", repository.selectedVersionId.value)
    }

    @Test
    fun `GIVEN the current version downloading WHEN one not downloaded arrives THEN keeps the current`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "WEB",
            currentStatus = DownloadStatus.IN_PROGRESS,
        )
        startSync()

        // When
        receive("KJV")

        // Then
        assertEquals("WEB", repository.selectedVersionId.value)
    }

    @Test
    fun `GIVEN the download of the current version paused WHEN one not downloaded arrives THEN keeps the current`() =
        runTest {
            // Given
            prepareScenario(
                syncedVersionId = "WEB",
                currentStatus = DownloadStatus.PAUSED,
            )
            startSync()

            // When
            receive("KJV")

            // Then
            assertEquals("WEB", repository.selectedVersionId.value)
        }

    @Test
    fun `GIVEN nothing downloaded of the current version WHEN one not downloaded arrives THEN selects it at once`() =
        runTest {
            // Given
            prepareScenario(
                syncedVersionId = "WEB",
                currentStatus = DownloadStatus.NOT_STARTED,
            )
            startSync()

            // When
            receive("KJV")

            // Then
            assertEquals("KJV", repository.selectedVersionId.value)
        }

    @Test
    fun `GIVEN a current version this device does not know WHEN one not downloaded arrives THEN selects it at once`() =
        runTest {
            // Given
            prepareScenario(
                selectedVersionId = "NIV",
                syncedVersionId = "NIV",
            )
            startSync()

            // When
            receive("KJV")

            // Then
            assertEquals("KJV", repository.selectedVersionId.value)
        }

    @Test
    fun `GIVEN a version waiting WHEN its download finishes THEN selects it and stops observing the versions`() =
        runTest {
            // Given
            prepareScenario(syncedVersionId = "KJV")
            startSync()
            val selectedWhileWaiting = repository.selectedVersionId.value

            // When
            finishArrivingDownload()

            // Then
            assertEquals("WEB" to "KJV", selectedWhileWaiting to repository.selectedVersionId.value)
            assertEquals(listOf("KJV"), repository.appliedVersionIds)
            assertEquals(0, bibleVersionDao.versions.subscriptionCount.value)
        }

    @Test
    fun `GIVEN a version waiting WHEN the current one is deleted from this device THEN selects the waiting one`() =
        runTest {
            // Given
            prepareScenario(syncedVersionId = "KJV")
            startSync()

            // When
            bibleVersionDao.versions.value = versions(
                currentStatus = DownloadStatus.NOT_STARTED,
                arrivingStatus = DownloadStatus.NOT_STARTED,
            )
            awaitRows()

            // Then
            assertEquals("KJV", repository.selectedVersionId.value)
        }

    @Test
    fun `GIVEN a version waiting WHEN another pick is made here THEN the waiting one no longer replaces it`() =
        runTest {
            // Given
            prepareScenario(syncedVersionId = "KJV")
            startSync()

            // When
            repository.syncedVersionId.value = "ACF"
            repository.updateSelectedVersionId("ACF")
            awaitRows()
            finishArrivingDownload()

            // Then
            assertEquals("ACF", repository.selectedVersionId.value)
            assertEquals(emptyList(), repository.appliedVersionIds)
        }

    @Test
    fun `GIVEN a version waiting WHEN the account moves back to the current one THEN the wait ends`() = runTest {
        // Given
        prepareScenario(syncedVersionId = "KJV")
        startSync()

        // When
        receive("WEB")
        finishArrivingDownload()

        // Then
        assertEquals("WEB", repository.selectedVersionId.value)
        assertEquals(emptyList(), repository.appliedVersionIds)
    }

    @Test
    fun `GIVEN nothing downloaded here WHEN a version this device does not know arrives THEN never selects it`() =
        runTest {
            // Given
            prepareScenario(
                syncedVersionId = "WEB",
                currentStatus = DownloadStatus.NOT_STARTED,
            )
            startSync()

            // When
            receive("FUTURE")

            // Then
            assertEquals("WEB", repository.selectedVersionId.value)
            assertEquals(emptyList(), repository.appliedVersionIds)
        }

    @Test
    fun `GIVEN the arriving version downloaded WHEN its id comes in another case THEN selects it as listed`() =
        runTest {
            // Given
            prepareScenario(
                syncedVersionId = "WEB",
                arrivingStatus = DownloadStatus.DONE,
            )
            startSync()

            // When
            receive("kjv")

            // Then
            assertEquals(
                expected = "KJV",
                actual = repository.selectedVersionId.value,
            )
        }

    @Test
    fun `GIVEN the current version stored in another case WHEN one not downloaded arrives THEN keeps the current`() =
        runTest {
            // Given
            prepareScenario(
                selectedVersionId = "web",
                syncedVersionId = "WEB",
            )
            startSync()

            // When
            receive("KJV")

            // Then
            assertEquals("web", repository.selectedVersionId.value)
        }

    @Test
    fun `GIVEN reading the versions fails WHEN one arrives THEN ends without throwing at the other syncs`() = runTest {
        // Given
        prepareScenario(syncedVersionId = "KJV")

        // When
        createUseCase(ThrowingBibleVersionDao()).invoke()

        // Then
        assertEquals("WEB", repository.selectedVersionId.value)
    }

    @Test
    fun `GIVEN the sync off WHEN a version downloaded here arrives THEN keeps the one of this device`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "WEB",
            arrivingStatus = DownloadStatus.DONE,
            isSyncEnabled = false,
        )
        startSync()

        // When
        receive("KJV")

        // Then
        assertEquals("WEB", repository.selectedVersionId.value)
        assertEquals(emptyList(), repository.appliedVersionIds)
    }

    @Test
    fun `GIVEN the sync off and no synced version WHEN the sync starts THEN offers nothing to the account`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = null,
            isSyncEnabled = false,
        )

        // When
        startSync()

        // Then
        assertEquals(0, repository.syncedVersionSeeds)
    }

    @Test
    fun `GIVEN the sync off while running WHEN it is turned on THEN follows the version of the account`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "KJV",
            arrivingStatus = DownloadStatus.DONE,
            isSyncEnabled = false,
        )
        startSync()
        val selectedWhileOff = repository.selectedVersionId.value

        // When
        repository.isSyncEnabled.value = true
        awaitRows()

        // Then
        assertEquals("WEB" to "KJV", selectedWhileOff to repository.selectedVersionId.value)
    }

    @Test
    fun `GIVEN a version waiting WHEN the sync is turned off THEN its finished download no longer selects it`() =
        runTest {
            // Given
            prepareScenario(syncedVersionId = "KJV")
            startSync()

            // When
            repository.isSyncEnabled.value = false
            awaitRows()
            finishArrivingDownload()

            // Then
            assertEquals("WEB", repository.selectedVersionId.value)
            assertEquals(emptyList(), repository.appliedVersionIds)
        }

    @Test
    fun `GIVEN an account with the sync off WHEN its version arrives before the switch THEN keeps the one here`() =
        runTest {
            // Given
            prepareScenario(
                syncedVersionId = null,
                arrivingStatus = DownloadStatus.DONE,
            )
            startSync()

            // When
            repository.syncedVersionId.value = "KJV"
            runCurrent()
            repository.isSyncEnabled.value = false
            awaitRows()

            // Then
            assertEquals("WEB", repository.selectedVersionId.value)
            assertEquals(emptyList(), repository.appliedVersionIds)
        }

    @Test
    fun `GIVEN the sync turned on elsewhere WHEN the switch arrives first THEN skips the old version`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "KJV",
            arrivingStatus = DownloadStatus.DONE,
            isSyncEnabled = false,
        )
        startSync()

        // When
        repository.isSyncEnabled.value = true
        runCurrent()
        repository.syncedVersionId.value = "ACF"
        awaitRows()

        // Then
        assertEquals("WEB", repository.selectedVersionId.value)
        assertEquals(emptyList(), repository.appliedVersionIds)
    }

    private fun TestScope.startSync() {
        backgroundScope.launch { createUseCase(bibleVersionDao).invoke() }
        awaitRows()
    }

    private fun TestScope.receive(versionId: String?) {
        repository.syncedVersionId.value = versionId
        awaitRows()
    }

    private fun TestScope.finishArrivingDownload() {
        bibleVersionDao.versions.value = versions(
            currentStatus = DownloadStatus.DONE,
            arrivingStatus = DownloadStatus.DONE,
        )
        awaitRows()
    }

    // The rows of the account arrive one after the other, and the use case waits for them.
    private fun TestScope.awaitRows() {
        advanceTimeBy(rowsArrivalTime)
        runCurrent()
    }

    private fun createUseCase(bibleVersionDao: BibleVersionDao): ObserveSelectedVersionSyncUseCase =
        ObserveSelectedVersionSyncUseCase(
            bibleRepository = repository,
            bibleVersionDao = bibleVersionDao,
        )

    private fun versions(
        currentStatus: DownloadStatus,
        arrivingStatus: DownloadStatus,
    ): List<BibleVersionEntity> = mapOf(
        "WEB" to currentStatus,
        "KJV" to arrivingStatus,
        "ACF" to DownloadStatus.NOT_STARTED,
    ).map { (id, status) ->
        BibleVersionEntity(
            id = id,
            status = status,
            totalChapters = 1189,
            contentVersion = "1.0.0",
        )
    }

    private fun prepareScenario(
        syncedVersionId: String?,
        selectedVersionId: String = "WEB",
        currentStatus: DownloadStatus = DownloadStatus.DONE,
        arrivingStatus: DownloadStatus = DownloadStatus.NOT_STARTED,
        isSyncEnabled: Boolean = true,
    ) {
        repository = FakeBibleRepository(
            bibles = emptyList(),
            selectedVersionId = selectedVersionId,
        )
        bibleVersionDao = FakeBibleVersionDao(
            versions(
                currentStatus = currentStatus,
                arrivingStatus = arrivingStatus,
            ),
        )
        repository.syncedVersionId.value = syncedVersionId
        repository.isSyncEnabled.value = isSyncEnabled
    }
}
