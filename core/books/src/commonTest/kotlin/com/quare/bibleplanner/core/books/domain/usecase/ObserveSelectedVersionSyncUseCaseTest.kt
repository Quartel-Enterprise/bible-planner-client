package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.model.VersionModel
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveSelectedVersionSyncUseCaseTest {
    private lateinit var repository: FakeBibleRepository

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
            assertEquals(0, repository.bibles.subscriptionCount.value)
        }

    @Test
    fun `GIVEN the arriving version downloaded here WHEN it arrives THEN selects it on this device only`() = runTest {
        // Given
        prepareScenario(
            syncedVersionId = "WEB",
            arrivingStatus = DownloadStatusModel.Downloaded,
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
            arrivingStatus = DownloadStatusModel.InProgress.Downloading(0.9f),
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
            currentStatus = DownloadStatusModel.InProgress.Downloading(0f),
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
                currentStatus = DownloadStatusModel.InProgress.Paused(0.5f),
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
                currentStatus = DownloadStatusModel.NotStarted,
            )
            startSync()

            // When
            receive("KJV")

            // Then
            assertEquals("KJV", repository.selectedVersionId.value)
        }

    @Test
    fun `GIVEN a current version missing from the list WHEN one not downloaded arrives THEN selects it at once`() =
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
    fun `GIVEN a version waiting WHEN its download finishes THEN selects it and stops observing the bibles`() =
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
            assertEquals(0, repository.bibles.subscriptionCount.value)
        }

    @Test
    fun `GIVEN a version waiting WHEN the current one is deleted from this device THEN selects the waiting one`() =
        runTest {
            // Given
            prepareScenario(syncedVersionId = "KJV")
            startSync()

            // When
            repository.bibles.value = bibles(
                currentStatus = DownloadStatusModel.NotStarted,
                arrivingStatus = DownloadStatusModel.NotStarted,
            )
            runCurrent()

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
            repository.setSelectedVersionId("ACF")
            runCurrent()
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
    fun `GIVEN nothing downloaded here WHEN a version this app does not list arrives THEN never selects it`() =
        runTest {
            // Given
            prepareScenario(
                syncedVersionId = "WEB",
                currentStatus = DownloadStatusModel.NotStarted,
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
                arrivingStatus = DownloadStatusModel.Downloaded,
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

    private fun TestScope.startSync() {
        backgroundScope.launch { ObserveSelectedVersionSyncUseCase(repository).invoke() }
        runCurrent()
    }

    private fun TestScope.receive(versionId: String?) {
        repository.syncedVersionId.value = versionId
        runCurrent()
    }

    private fun TestScope.finishArrivingDownload() {
        repository.bibles.value = bibles(
            currentStatus = DownloadStatusModel.Downloaded,
            arrivingStatus = DownloadStatusModel.Downloaded,
        )
        runCurrent()
    }

    private fun bibles(
        currentStatus: DownloadStatusModel,
        arrivingStatus: DownloadStatusModel,
    ): List<BibleModel> = mapOf(
        "WEB" to currentStatus,
        "KJV" to arrivingStatus,
        "ACF" to DownloadStatusModel.NotStarted,
    ).map { (id, downloadStatus) ->
        BibleModel(
            version = VersionModel(
                id = id,
                name = id,
                version = "1.0.0",
                language = Language.ENGLISH,
                chapters = 1189,
                size = null,
            ),
            downloadedChapters = 0,
            downloadStatus = downloadStatus,
            isSelected = false,
            isWaitingForDownload = false,
            hasPendingUpdate = false,
        )
    }

    private fun prepareScenario(
        syncedVersionId: String?,
        selectedVersionId: String = "WEB",
        currentStatus: DownloadStatusModel = DownloadStatusModel.Downloaded,
        arrivingStatus: DownloadStatusModel = DownloadStatusModel.NotStarted,
    ) {
        repository = FakeBibleRepository(
            bibles = bibles(
                currentStatus = currentStatus,
                arrivingStatus = arrivingStatus,
            ),
            selectedVersionId = selectedVersionId,
        )
        repository.syncedVersionId.value = syncedVersionId
    }
}
