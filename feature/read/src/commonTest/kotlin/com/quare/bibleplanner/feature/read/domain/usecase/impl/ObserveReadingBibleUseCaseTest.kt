package com.quare.bibleplanner.feature.read.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.books.testing.FakeDeletedVersionRepository
import com.quare.bibleplanner.core.books.testing.bibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ObserveReadingBibleUseCaseTest {
    private val selectedVersionId = "ACF"
    private val neverDownloaded = listOf(
        bibleModel(
            id = selectedVersionId,
            isSelected = true,
            downloadStatus = DownloadStatusModel.NotStarted,
        ),
        bibleModel(
            id = "KJV",
            downloadStatus = DownloadStatusModel.NotStarted,
        ),
    )
    private lateinit var bibleRepository: FakeBibleRepository
    private lateinit var deletedVersionRepository: FakeDeletedVersionRepository
    private lateinit var useCase: ObserveReadingBibleUseCase

    @Test
    fun `GIVEN no version ever downloaded WHEN observing on Windows THEN downloads for the first reading`() = runTest {
        // Given
        prepareScenario()

        // When
        val isFirstReading = useCase().first().isFirstReadingDownload

        // Then
        assertTrue(isFirstReading)
    }

    @Test
    fun `GIVEN no version ever downloaded WHEN observing on another platform THEN downloads nothing by itself`() =
        runTest {
            // Given
            prepareScenario(isAutomatic = false)

            // When
            val isFirstReading = useCase().first().isFirstReadingDownload

            // Then
            assertFalse(isFirstReading)
        }

    @Test
    fun `GIVEN another version downloaded WHEN observing THEN downloads nothing by itself`() = runTest {
        // Given
        prepareScenario(bibles = biblesWithOther(DownloadStatusModel.Downloaded))

        // When
        val isFirstReading = useCase().first().isFirstReadingDownload

        // Then
        assertFalse(isFirstReading)
    }

    @Test
    fun `GIVEN another version downloaded WHEN observing THEN the chapter can be read in it`() = runTest {
        // Given
        prepareScenario(bibles = biblesWithOther(DownloadStatusModel.Downloaded))

        // When
        val readableVersionId = useCase().first().readableVersionId

        // Then
        assertEquals(neverDownloaded.first { !it.isSelected }.version.id, readableVersionId)
    }

    @Test
    fun `GIVEN another version downloading WHEN observing THEN downloads nothing by itself`() = runTest {
        // Given
        prepareScenario(bibles = biblesWithOther(DownloadStatusModel.InProgress.Downloading(progress = 0f)))

        // When
        val isFirstReading = useCase().first().isFirstReadingDownload

        // Then
        assertFalse(isFirstReading)
    }

    @Test
    fun `GIVEN another version paused WHEN observing THEN downloads nothing by itself`() = runTest {
        // Given
        prepareScenario(bibles = biblesWithOther(DownloadStatusModel.InProgress.Paused(progress = 0f)))

        // When
        val isFirstReading = useCase().first().isFirstReadingDownload

        // Then
        assertFalse(isFirstReading)
    }

    @Test
    fun `GIVEN a version once deleted WHEN observing THEN downloads nothing by itself`() = runTest {
        // Given
        prepareScenario(hasDeletedVersion = true)

        // When
        val isFirstReading = useCase().first().isFirstReadingDownload

        // Then
        assertFalse(isFirstReading)
    }

    @Test
    fun `GIVEN a list without the selected version WHEN observing THEN downloads nothing by itself`() = runTest {
        // Given
        prepareScenario(bibles = neverDownloaded.filterNot(BibleModel::isSelected))

        // When
        val isFirstReading = useCase().first().isFirstReadingDownload

        // Then
        assertFalse(isFirstReading)
    }

    @Test
    fun `GIVEN no list of versions yet WHEN it loads THEN downloads only from then on`() = runTest {
        // Given
        prepareScenario(bibles = emptyList())
        val emissions = collectEmissions()

        // When
        bibleRepository.bibles.value = neverDownloaded
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(false, true),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN a first reading WHEN a version is deleted THEN stops downloading by itself`() = runTest {
        // Given
        prepareScenario()
        val emissions = collectEmissions()

        // When
        deletedVersionRepository.setVersionDeleted()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(true, false),
            actual = emissions,
        )
    }

    private fun biblesWithOther(status: DownloadStatusModel): List<BibleModel> = neverDownloaded.map { bible ->
        if (bible.isSelected) bible else bible.copy(downloadStatus = status)
    }

    private fun TestScope.collectEmissions(): List<Boolean> {
        val emissions = mutableListOf<Boolean>()
        backgroundScope.launch {
            useCase().map { it.isFirstReadingDownload }.distinctUntilChanged().collect(
                emissions::add,
            )
        }
        runCurrent()
        return emissions
    }

    private fun prepareScenario(
        isAutomatic: Boolean = true,
        bibles: List<BibleModel> = neverDownloaded,
        hasDeletedVersion: Boolean = false,
    ) {
        bibleRepository = FakeBibleRepository(
            bibles = bibles,
            selectedVersionId = selectedVersionId,
        )
        deletedVersionRepository = FakeDeletedVersionRepository(hasDeletedVersion)
        useCase = ObserveReadingBibleUseCase(
            isFirstReadingDownloadAutomatic = { isAutomatic },
            bibleRepository = bibleRepository,
            deletedVersionRepository = deletedVersionRepository,
        )
    }
}
