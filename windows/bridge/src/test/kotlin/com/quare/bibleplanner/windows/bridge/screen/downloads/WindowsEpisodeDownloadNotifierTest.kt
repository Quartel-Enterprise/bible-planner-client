package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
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
internal class WindowsEpisodeDownloadNotifierTest {
    private val english = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 3,
        language = Language.ENGLISH,
    )
    private val spanish = english.copy(language = Language.SPANISH)
    private lateinit var downloads: WindowsDownloads
    private lateinit var notifier: WindowsEpisodeDownloadNotifier
    private lateinit var actions: List<DownloadsAction>

    @Test
    fun `GIVEN no download WHEN an episode starts THEN the progress opens at zero and tells nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        notifier.showStarted(english)

        // Then
        assertEquals(0f, downloads.state.first().progress)
        assertEquals(emptyList(), actions)
    }

    @Test
    fun `GIVEN an episode downloading WHEN it moves on THEN the progress follows it`() = runTest {
        // Given
        prepareScenario(downloading = listOf(english))

        // When
        notifier.showProgress(
            key = english,
            progress = 0.75f,
        )

        // Then
        assertEquals(0.75f, downloads.state.first().progress)
    }

    @Test
    fun `GIVEN one episode in two languages WHEN one moves on THEN they count as two downloads`() = runTest {
        // Given
        prepareScenario(downloading = listOf(english, spanish))

        // When
        notifier.showProgress(
            key = english,
            progress = 0.5f,
        )

        // Then
        assertEquals(0.25f, downloads.state.first().progress)
    }

    @Test
    fun `GIVEN one episode in two languages WHEN one completes THEN the other stays on the progress`() = runTest {
        // Given
        prepareScenario(downloading = listOf(english, spanish))
        notifier.showProgress(
            key = spanish,
            progress = 0.25f,
        )

        // When
        notifier.showComplete(english)

        // Then
        assertEquals(0.25f, downloads.state.first().progress)
    }

    @Test
    fun `GIVEN one episode in two languages WHEN both are dismissed THEN each takes its own notification away`() =
        runTest {
            // Given
            prepareScenario(downloading = listOf(english, spanish))

            // When
            notifier.dismiss(english)
            notifier.dismiss(spanish)

            // Then
            assertEquals<List<DownloadsAction>>(
                listOf(
                    DownloadsAction.Dismiss(id = "episode-GEN-3-ENGLISH"),
                    DownloadsAction.Dismiss(id = "episode-GEN-3-SPANISH"),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN an episode downloading WHEN it pauses THEN it leaves the progress and tells nothing`() = runTest {
        // Given
        prepareScenario(downloading = listOf(english))

        // When
        notifier.showPaused(english)

        // Then
        assertNull(downloads.state.first().progress)
        assertEquals(emptyList(), actions)
    }

    @Test
    fun `GIVEN an episode downloading WHEN it completes THEN it leaves the progress and tells it worked once`() =
        runTest {
            // Given
            prepareScenario(downloading = listOf(english))

            // When
            notifier.showComplete(english)

            // Then
            assertNull(downloads.state.first().progress)
            assertEquals<List<DownloadsAction>>(
                listOf(
                    DownloadsAction.EpisodeEnded(
                        id = "episode-GEN-3-ENGLISH",
                        bookId = BookId.GEN,
                        episode = 3,
                        isSuccess = true,
                    ),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN an episode downloading WHEN it fails THEN it leaves the progress and tells it failed once`() = runTest {
        // Given
        prepareScenario(downloading = listOf(english))

        // When
        notifier.showFailed(english)

        // Then
        assertNull(downloads.state.first().progress)
        assertEquals<List<DownloadsAction>>(
            listOf(
                DownloadsAction.EpisodeEnded(
                    id = "episode-GEN-3-ENGLISH",
                    bookId = BookId.GEN,
                    episode = 3,
                    isSuccess = false,
                ),
            ),
            actions,
        )
    }

    @Test
    fun `GIVEN an episode downloading WHEN dismissing it THEN it leaves the progress and its notification goes`() =
        runTest {
            // Given
            prepareScenario(downloading = listOf(english))

            // When
            notifier.dismiss(english)

            // Then
            assertNull(downloads.state.first().progress)
            assertEquals<List<DownloadsAction>>(listOf(DownloadsAction.Dismiss(id = "episode-GEN-3-ENGLISH")), actions)
        }

    @Test
    fun `GIVEN a dismissed episode WHEN its last progress arrives THEN it does not come back`() = runTest {
        // Given
        prepareScenario(downloading = listOf(english))
        notifier.dismiss(english)

        // When
        notifier.showProgress(
            key = english,
            progress = 0.75f,
        )

        // Then
        assertNull(downloads.state.first().progress)
    }

    @Test
    fun `GIVEN nothing downloading WHEN dismissing all THEN the notification of every episode goes`() = runTest {
        // Given
        prepareScenario()

        // When
        notifier.dismissAll()

        // Then
        assertEquals<List<DownloadsAction>>(listOf(DownloadsAction.DismissEpisodes), actions)
    }

    @Test
    fun `GIVEN an episode downloading WHEN keeping only others THEN nothing changes`() = runTest {
        // Given
        prepareScenario(downloading = listOf(english))
        notifier.showProgress(
            key = english,
            progress = 0.5f,
        )

        // When
        notifier.keepOnly(setOf(spanish))

        // Then
        assertEquals(0.5f, downloads.state.first().progress)
        assertEquals(emptyList(), actions)
    }

    private suspend fun TestScope.prepareScenario(downloading: List<EpisodeDownloadKeyModel> = emptyList()) {
        downloads = WindowsDownloads()
        notifier = WindowsEpisodeDownloadNotifier(downloads)
        actions = mutableListOf<DownloadsAction>().also { received ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { downloads.actions.toList(received) }
        }
        downloading.forEach { key -> notifier.showStarted(key) }
    }
}
