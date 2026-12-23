package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.fake.FakeWatchEpisodesObserver
import com.quare.bibleplanner.core.watch.fake.failedWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.watchEpisodes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchEpisodesPresenterTest {
    private lateinit var observer: FakeWatchEpisodesObserver
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var presenter: WatchEpisodesPresenter
    private lateinit var actions: List<WatchEpisodesUiAction>

    @Test
    fun `GIVEN a catalog that did not answer yet WHEN opening THEN shows it loading`() = runTest {
        // Given
        prepareScenario(episodes = null)

        // When
        runCurrent()

        // Then
        assertEquals(WatchEpisodesUiState.Loading, presenter.uiState.value)
    }

    @Test
    fun `GIVEN an episode on the page WHEN another is heard partway THEN shows that one`() = runTest {
        // Given
        prepareScenario(episodes = genesisEpisodes(heardEpisode = 1))
        runCurrent()

        // When
        observer.episodes.value = genesisEpisodes(heardEpisode = 2)
        runCurrent()

        // Then
        assertEquals(2, assertIs<WatchEpisodesUiState.Loaded>(presenter.uiState.value).episodeNumber)
    }

    @Test
    fun `GIVEN an episode on the page WHEN tapping listen THEN opens the player on it and tracks the tap`() = runTest {
        // Given
        prepareScenario(episodes = genesisEpisodes(heardEpisode = 1))
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodesUiEvent.OnListenClick)
        runCurrent()

        // Then
        assertEquals(
            listOf<WatchEpisodesUiAction>(
                WatchEpisodesUiAction.OpenPlayer(
                    bookId = BookId.GEN,
                    episodeNumber = 1,
                ),
            ),
            actions,
        )
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                "episode_series_continue_clicked" to mapOf(
                    "book_id" to "gen",
                    "episode_number" to 1,
                    "source" to "watch_episodes",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN no episode on the page WHEN tapping listen THEN does nothing`() = runTest {
        // Given
        prepareScenario(episodes = null)
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodesUiEvent.OnListenClick)
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the page WHEN tapping all episodes THEN opens the list`() = runTest {
        // Given
        prepareScenario(episodes = genesisEpisodes(heardEpisode = 1))
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodesUiEvent.OnAllEpisodesClick)
        runCurrent()

        // Then
        assertEquals(listOf<WatchEpisodesUiAction>(WatchEpisodesUiAction.OpenEpisodeList), actions)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a failed catalog WHEN retrying THEN asks for it again and shows its episode`() = runTest {
        // Given
        prepareScenario(episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION))
        runCurrent()
        val stateBefore = presenter.uiState.value

        // When
        presenter.onEvent(WatchEpisodesUiEvent.OnRetryClick)
        observer.episodes.value = genesisEpisodes(heardEpisode = 1)
        runCurrent()

        // Then
        assertEquals(WatchEpisodesUiState.Unavailable(WatchEpisodesUnavailableReason.NO_CONNECTION), stateBefore)
        assertEquals(2, observer.collectionCount)
        assertIs<WatchEpisodesUiState.Loaded>(presenter.uiState.value)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>("episodes_retry_clicked" to mapOf("screen" to "watch_episodes")),
            trackedEvents,
        )
    }

    private fun genesisEpisodes(heardEpisode: Int): WatchEpisodesModel = watchEpisodes(
        series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = (0..2).map { number -> episode(number) },
                progress = listOf(
                    progress(
                        episode = heardEpisode,
                        positionSeconds = 60.0,
                    ),
                ),
            ),
        ),
    )

    private fun TestScope.prepareScenario(episodes: WatchEpisodesModel?) {
        observer = FakeWatchEpisodesObserver(episodes)
        trackedEvents = mutableListOf()
        presenter = WatchEpisodesPresenter(
            coroutineScope = backgroundScope,
            observeWatchEpisodes = observer,
            watchEpisodesUiStateMapper = WatchEpisodesUiStateMapper(
                continueEpisodeSelector = ContinueEpisodeSelector(),
                languagePicker = EpisodeLanguagePicker(),
            ),
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        actions = mutableListOf<WatchEpisodesUiAction>().also { collected ->
            backgroundScope.launch { presenter.uiAction.collect(collected::add) }
        }
    }
}
