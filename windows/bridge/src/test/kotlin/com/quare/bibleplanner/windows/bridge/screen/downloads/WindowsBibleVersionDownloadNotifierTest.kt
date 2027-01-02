package com.quare.bibleplanner.windows.bridge.screen.downloads

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class WindowsBibleVersionDownloadNotifierTest {
    private lateinit var downloads: WindowsDownloads
    private lateinit var notifier: WindowsBibleVersionDownloadNotifier
    private lateinit var actions: List<DownloadsAction>

    @Test
    fun `GIVEN no download WHEN a version shows its progress THEN it is the progress and tells nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        notifier.showProgress(
            versionId = "nvi",
            versionName = "NVI",
            progress = 0.25f,
        )

        // Then
        assertEquals(0.25f, downloads.state.first().progress)
        assertEquals(emptyList(), actions)
    }

    @Test
    fun `GIVEN a version downloading WHEN it moves on THEN the progress follows it`() = runTest {
        // Given
        prepareScenario(downloading = listOf("nvi"))

        // When
        notifier.showProgress(
            versionId = "nvi",
            versionName = "NVI",
            progress = 0.75f,
        )

        // Then
        assertEquals(0.75f, downloads.state.first().progress)
    }

    @Test
    fun `GIVEN two versions downloading WHEN one completes THEN the progress is of the other`() = runTest {
        // Given
        prepareScenario(downloading = listOf("nvi", "acf"))
        notifier.showProgress(
            versionId = "acf",
            versionName = "ACF",
            progress = 0.75f,
        )

        // When
        notifier.showComplete(
            versionId = "nvi",
            versionName = "NVI",
        )

        // Then
        assertEquals(0.75f, downloads.state.first().progress)
    }

    @Test
    fun `GIVEN a version downloading WHEN it pauses THEN it leaves the progress and tells nothing`() = runTest {
        // Given
        prepareScenario(downloading = listOf("nvi"))

        // When
        notifier.showPaused(
            versionId = "nvi",
            versionName = "NVI",
            progress = 0.5f,
        )

        // Then
        assertNull(downloads.state.first().progress)
        assertEquals(emptyList(), actions)
    }

    @Test
    fun `GIVEN a version downloading WHEN it completes THEN it leaves the progress and tells it worked once`() =
        runTest {
            // Given
            prepareScenario(downloading = listOf("nvi"))

            // When
            notifier.showComplete(
                versionId = "nvi",
                versionName = "NVI",
            )

            // Then
            assertNull(downloads.state.first().progress)
            assertEquals<List<DownloadsAction>>(
                listOf(
                    DownloadsAction.VersionEnded(
                        id = "version-nvi",
                        name = "NVI",
                        isSuccess = true,
                    ),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN a version downloading WHEN it fails THEN it leaves the progress and tells it failed once`() = runTest {
        // Given
        prepareScenario(downloading = listOf("nvi"))

        // When
        notifier.showError(
            versionId = "nvi",
            versionName = "NVI",
        )

        // Then
        assertNull(downloads.state.first().progress)
        assertEquals<List<DownloadsAction>>(
            listOf(
                DownloadsAction.VersionEnded(
                    id = "version-nvi",
                    name = "NVI",
                    isSuccess = false,
                ),
            ),
            actions,
        )
    }

    @Test
    fun `GIVEN a version downloading WHEN dismissing it THEN it leaves the progress and its notification goes`() =
        runTest {
            // Given
            prepareScenario(downloading = listOf("nvi"))

            // When
            notifier.dismiss("nvi")

            // Then
            assertNull(downloads.state.first().progress)
            assertEquals<List<DownloadsAction>>(listOf(DownloadsAction.Dismiss(id = "version-nvi")), actions)
        }

    private suspend fun TestScope.prepareScenario(downloading: List<String> = emptyList()) {
        downloads = WindowsDownloads()
        notifier = WindowsBibleVersionDownloadNotifier(downloads)
        actions = mutableListOf<DownloadsAction>().also { received ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { downloads.actions.toList(received) }
        }
        downloading.forEach { versionId ->
            notifier.showProgress(
                versionId = versionId,
                versionName = versionId.uppercase(),
                progress = 0.5f,
            )
        }
    }
}
