package com.quare.bibleplanner.feature.read.presentation.download

import com.quare.bibleplanner.core.books.testing.FakeBibleVersionDownloaderFacade
import com.quare.bibleplanner.core.books.testing.bibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import com.quare.bibleplanner.feature.read.domain.model.ReadingBibleModel
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveReadingBible
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

internal class ReadVersionDownloaderTest {
    private val versionId = "ACF"
    private val content = MutableStateFlow<ReadContentUiState>(ReadContentUiState.Loading)
    private val isFirstReading = MutableStateFlow(true)
    private val hasVersions = MutableStateFlow(true)
    private val syncStatus = MutableStateFlow(InitialSyncStatus.IDLE)
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private var notificationPermissionRequests = 0
    private lateinit var downloaderFacade: FakeBibleVersionDownloaderFacade
    private val selectedVersions = mutableSetOf<String>()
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
        isFirstReading.value = false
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
    fun `GIVEN a list of versions that does not load WHEN tapping download THEN starts and tracks nothing`() = runTest {
        // Given
        isFirstReading.value = false
        hasVersions.value = false
        prepareScenario()

        // When
        downloader.download(missingChapter(versionName = ""))

        // Then
        assertEquals(listOf("load versions"), downloaderFacade.calls)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an app that waits for a tap and no list of versions WHEN tapping download THEN downloads right away`() =
        runTest {
            // Given
            isFirstReading.value = false
            hasVersions.value = false
            prepareScenario(isAutomatic = false)

            // When
            downloader.download(missingChapter(versionName = ""))

            // Then
            assertEquals(
                expected = listOf("download ACF"),
                actual = downloaderFacade.calls,
            )
        }

    @Test
    fun `GIVEN two open readers WHEN both miss their chapter THEN starts and tracks the download once`() = runTest {
        // Given
        prepareScenario()
        openReader()
        openReader()

        // When
        content.value = missingChapter()
        runCurrent()
        isFirstReading.value = false
        runCurrent()

        // Then
        assertEquals(listOf("download ACF"), downloaderFacade.calls)
        assertEquals(1, trackedEvents.size)
    }

    @Test
    fun `GIVEN the account data on its way WHEN it takes 15 seconds THEN downloads the version`() = runTest {
        // Given
        syncStatus.value = InitialSyncStatus.BRINGING_DATA
        content.value = missingChapter()
        prepareScenario()
        openReader()

        // When
        advanceTimeBy(15.seconds)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("download ACF"),
            actual = downloaderFacade.calls,
        )
    }

    @Test
    fun `GIVEN a first reading without a list of versions WHEN tapping download loads it THEN downloads only once`() =
        runTest {
            // Given
            isFirstReading.value = false
            hasVersions.value = false
            content.value = missingChapter(versionName = "")
            prepareScenario(
                onLoadVersions = {
                    hasVersions.value = true
                    isFirstReading.value = true
                },
            )
            openReader()

            // When
            downloader.download(content.value)
            runCurrent()

            // Then
            assertEquals(listOf("load versions", "download ACF"), downloaderFacade.calls)
            assertEquals(
                listOf(
                    downloadStarted(
                        isResume = false,
                        source = "first_reading",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the account data on its way WHEN it brings another version THEN starts nothing`() = runTest {
        // Given
        syncStatus.value = InitialSyncStatus.BRINGING_DATA
        prepareScenario()
        openReader()
        content.value = missingChapter()
        runCurrent()

        // When
        isFirstReading.value = false
        syncStatus.value = InitialSyncStatus.COMPLETED
        runCurrent()

        // Then
        assertTrue(downloaderFacade.calls.isEmpty())
    }

    @Test
    fun `GIVEN the account data on its way WHEN it arrives with no other version THEN downloads the version`() =
        runTest {
            // Given
            syncStatus.value = InitialSyncStatus.BRINGING_DATA
            content.value = missingChapter()
            prepareScenario()
            openReader()
            val callsWhileSyncing = downloaderFacade.calls.toList()

            // When
            syncStatus.value = InitialSyncStatus.COMPLETED
            runCurrent()

            // Then
            assertTrue(callsWhileSyncing.isEmpty())
            assertEquals(listOf("download ACF"), downloaderFacade.calls)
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
        prepareScenario(observeReadingBible = { flowOf(readingBible(isFirstReading = answers.removeFirst())) })
        openReader()

        // When
        content.value = missingChapter()
        runCurrent()

        // Then
        assertTrue(downloaderFacade.calls.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a failed download WHEN the connection is fixed THEN downloads again`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.resumeWhenFixed(missingChapter(isResumedWhenFixed = true))

        // Then
        assertEquals(1, trackedEvents.size)
    }

    @Test
    fun `GIVEN no list of versions WHEN the connection is fixed THEN only loads the list`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.resumeWhenFixed(
            missingChapter(
                versionName = "",
                isResumedWhenFixed = true,
            ),
        )

        // Then
        assertEquals(listOf("load versions"), downloaderFacade.calls)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a download nobody asked for WHEN the connection is fixed THEN starts nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.resumeWhenFixed(missingChapter())

        // Then
        assertTrue(downloaderFacade.calls.isEmpty())
    }

    @Test
    fun `GIVEN another version downloaded WHEN reading in it THEN selects it and tracks it`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.readInDownloadedVersion(missingChapter(readableVersionId = "ACF"))

        // Then
        assertEquals(setOf("ACF"), selectedVersions)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                "bible_version_selected" to mapOf(
                    "version_id" to "ACF",
                    "source" to "reader",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN no other version downloaded WHEN reading in one THEN changes nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        downloader.readInDownloadedVersion(missingChapter())

        // Then
        assertTrue(selectedVersions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    private fun readingBible(
        isFirstReading: Boolean,
        hasVersions: Boolean = true,
    ): ReadingBibleModel = ReadingBibleModel(
        bible = bibleModel(id = versionId).takeIf { hasVersions },
        isFirstReadingDownload = isFirstReading,
        readableVersionId = null,
    )

    private fun missingChapter(
        versionName: String = "Almeida",
        downloadStatus: DownloadStatusModel = DownloadStatusModel.NotStarted,
        isDownloadStalled: Boolean = false,
        readableVersionId: String? = null,
        isResumedWhenFixed: Boolean = false,
    ): ReadContentUiState = ReadContentUiState.Error.ChapterNotFound(
        errorUiEvent = ReadUiEvent.ManageBibleVersions,
        selectedBibleVersionName = versionName,
        downloadStatus = downloadStatus,
        versionSizeInBytes = null,
        isDownloadStalled = isDownloadStalled,
        problem = null,
        readableVersionId = readableVersionId,
        isResumedWhenFixed = isResumedWhenFixed,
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
        observeReadingBible: ObserveReadingBible = ObserveReadingBible {
            combine(isFirstReading, hasVersions) { isFirstReading, hasVersions ->
                readingBible(
                    isFirstReading = isFirstReading,
                    hasVersions = hasVersions,
                )
            }
        },
        isAutomatic: Boolean = true,
        onLoadVersions: () -> Unit = {},
    ) {
        downloaderFacade = FakeBibleVersionDownloaderFacade()
        downloader = ReadVersionDownloader(
            isFirstReadingDownloadAutomatic = { isAutomatic },
            downloaderFacade = downloaderFacade,
            getSelectedVersionIdFlow = { flowOf(versionId) },
            initializeBibleVersions = {
                downloaderFacade.calls += "load versions"
                onLoadVersions()
            },
            observeReadingBible = observeReadingBible,
            observeInitialSyncStatus = { syncStatus },
            requestDownloadNotificationPermission = { notificationPermissionRequests++ },
            setSelectedVersion = { versionId -> selectedVersions.add(versionId) },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }
}
