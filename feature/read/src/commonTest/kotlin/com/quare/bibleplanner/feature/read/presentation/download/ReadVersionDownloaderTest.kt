package com.quare.bibleplanner.feature.read.presentation.download

import com.quare.bibleplanner.core.books.testing.FakeBibleVersionDownloaderFacade
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveFirstReadingDownload
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class ReadVersionDownloaderTest {
    private val versionId = "ACF"
    private val content = MutableStateFlow<ReadContentUiState>(ReadContentUiState.Loading)
    private val isFirstReading = MutableStateFlow(true)
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private var notificationPermissionRequests = 0
    private lateinit var downloaderFacade: FakeBibleVersionDownloaderFacade
    private lateinit var downloader: ReadVersionDownloader

    @Test
    fun `GIVEN a version not started WHEN tapping download THEN only downloads it`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.download(missingChapter())

        // Then
        assertEquals(
            expected = listOf("download ACF"),
            actual = downloaderFacade.calls,
        )
    }

    @Test
    fun `GIVEN a version not started WHEN tapping download THEN tracks a fresh start from the reader`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.download(missingChapter())

        // Then
        assertEquals(
            expected = listOf(
                downloadStarted(
                    isResume = false,
                    source = "reader",
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a version not started WHEN tapping download THEN asks for the notification permission`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.download(missingChapter())

        // Then
        assertEquals(
            expected = 1,
            actual = notificationPermissionRequests,
        )
    }

    @Test
    fun `GIVEN no list of versions WHEN tapping download THEN loads the list before downloading`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.download(missingChapter(versionName = ""))

        // Then
        assertEquals(
            expected = listOf("load versions", "download ACF"),
            actual = downloaderFacade.calls,
        )
    }

    @Test
    fun `GIVEN a paused download WHEN tapping download THEN downloads it without pausing it again`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.download(missingChapter(downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.5f)))

        // Then
        assertEquals(
            expected = listOf("download ACF"),
            actual = downloaderFacade.calls,
        )
    }

    @Test
    fun `GIVEN a paused download WHEN tapping download THEN tracks a resume`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.download(missingChapter(downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.5f)))

        // Then
        assertEquals(
            expected = listOf(
                downloadStarted(
                    isResume = true,
                    source = "reader",
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a stalled download WHEN tapping download THEN pauses it and downloads it again`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.download(stalledChapter())

        // Then
        assertEquals(
            expected = listOf("pause ACF", "download ACF"),
            actual = downloaderFacade.calls,
        )
    }

    @Test
    fun `GIVEN a stalled download WHEN tapping download THEN tracks a resume`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.download(stalledChapter())

        // Then
        assertEquals(
            expected = listOf(
                downloadStarted(
                    isResume = true,
                    source = "reader",
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a first reading WHEN the chapter turns out missing THEN downloads the selected version`() = runTest {
        // Given
        prepareScenario()
        openReader()

        // When
        content.value = missingChapter()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("download ACF"),
            actual = downloaderFacade.calls,
        )
    }

    @Test
    fun `GIVEN a first reading WHEN its download starts THEN tracks it as such`() = runTest {
        // Given
        prepareScenario()
        openReader()

        // When
        content.value = missingChapter()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                downloadStarted(
                    isResume = false,
                    source = "first_reading",
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a first reading WHEN its download starts THEN does not ask for the notification permission`() = runTest {
        // Given
        prepareScenario()
        openReader()

        // When
        content.value = missingChapter()
        runCurrent()

        // Then
        assertEquals(
            expected = 0,
            actual = notificationPermissionRequests,
        )
    }

    @Test
    fun `GIVEN a first reading download started WHEN it progresses THEN does not start it again`() = runTest {
        // Given
        prepareScenario()
        openReader()
        content.value = missingChapter()
        runCurrent()

        // When
        isFirstReading.value = false
        listOf(0f, 0.1f, 0.2f).forEach { progress ->
            content.value = missingChapter(downloadStatus = DownloadStatusModel.InProgress.Downloading(progress))
            runCurrent()
        }

        // Then
        assertEquals(
            expected = listOf("download ACF"),
            actual = downloaderFacade.calls,
        )
    }

    @Test
    fun `GIVEN not a first reading WHEN the chapter turns out missing THEN starts nothing`() = runTest {
        // Given
        isFirstReading.value = false
        prepareScenario()
        openReader()

        // When
        content.value = missingChapter()
        runCurrent()

        // Then
        assertTrue(downloaderFacade.calls.isEmpty())
    }

    @Test
    fun `GIVEN a first reading WHEN the chapter has its text THEN starts nothing`() = runTest {
        // Given
        prepareScenario()
        openReader()

        // When
        content.value = ReadContentUiState.Success(chapters = emptyList())
        runCurrent()

        // Then
        assertTrue(downloaderFacade.calls.isEmpty())
    }

    @Test
    fun `GIVEN a missing chapter without a list of versions WHEN the list loads THEN downloads the version`() =
        runTest {
            // Given
            isFirstReading.value = false
            content.value = missingChapter(versionName = "")
            prepareScenario()
            openReader()

            // When
            isFirstReading.value = true
            runCurrent()

            // Then
            assertEquals(
                expected = listOf("download ACF"),
                actual = downloaderFacade.calls,
            )
        }

    @Test
    fun `GIVEN a version deleted right after the decision WHEN about to start THEN starts nothing`() = runTest {
        // Given
        val answers = ArrayDeque(listOf(true, false))
        prepareScenario(observeFirstReadingDownload = { flowOf(answers.removeFirst()) })
        openReader()

        // When
        content.value = missingChapter()
        runCurrent()

        // Then
        assertTrue(downloaderFacade.calls.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    private fun missingChapter(
        versionName: String = "Almeida",
        downloadStatus: DownloadStatusModel = DownloadStatusModel.NotStarted,
        isDownloadStalled: Boolean = false,
    ): ReadContentUiState = ReadContentUiState.Error.ChapterNotFound(
        errorUiEvent = ReadUiEvent.ManageBibleVersions,
        selectedBibleVersionName = versionName,
        downloadStatus = downloadStatus,
        versionSizeInBytes = null,
        isDownloadStalled = isDownloadStalled,
    )

    private fun stalledChapter(): ReadContentUiState = missingChapter(
        downloadStatus = DownloadStatusModel.InProgress.Downloading(progress = 0.5f),
        isDownloadStalled = true,
    )

    private fun downloadStarted(
        isResume: Boolean,
        source: String,
    ): Pair<String, Map<String, Any>> = "bible_version_download_started" to mapOf(
        "version_id" to versionId,
        "is_resume" to isResume,
        "source" to source,
    )

    private fun TestScope.openReader() {
        backgroundScope.launch { downloader.downloadForFirstReading(content) }
        runCurrent()
    }

    private fun prepareScenario(
        observeFirstReadingDownload: ObserveFirstReadingDownload = ObserveFirstReadingDownload { isFirstReading },
    ) {
        downloaderFacade = FakeBibleVersionDownloaderFacade()
        downloader = ReadVersionDownloader(
            downloaderFacade = downloaderFacade,
            getSelectedVersionIdFlow = { flowOf(versionId) },
            initializeBibleVersions = { downloaderFacade.calls += "load versions" },
            observeFirstReadingDownload = observeFirstReadingDownload,
            requestDownloadNotificationPermission = { notificationPermissionRequests++ },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }
}
