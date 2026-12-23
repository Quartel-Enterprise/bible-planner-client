package com.quare.bibleplanner.core.watch.presentation.episodelist

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.fake.FakeWatchEpisodesObserver
import com.quare.bibleplanner.core.watch.fake.failedWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.watchEpisodes
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * A Pro account whose only series is Genesis, with episodes 0, 1 and 2, unless a test says otherwise.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchEpisodeListPresenterTest {
    private lateinit var observer: FakeWatchEpisodesObserver
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var presenter: WatchEpisodeListPresenter
    private lateinit var actions: List<WatchEpisodeListUiAction>

    @Test
    fun `GIVEN a catalog that did not answer yet WHEN opening THEN shows it loading`() = runTest {
        // Given
        prepareScenario(episodes = null)

        // When
        runCurrent()

        // Then
        assertEquals(WatchEpisodeListUiState.Loading, presenter.uiState.value)
    }

    @Test
    fun `GIVEN an episode playing WHEN opening the list THEN its row is playing`() = runTest {
        // Given
        prepareScenario()
        play(episode = 1)

        // When
        runCurrent()

        // Then
        assertEquals(listOf(1), playingRows())
    }

    @Test
    fun `GIVEN an episode playing WHEN the player goes to the next THEN the playing row follows it`() = runTest {
        // Given
        prepareScenario()
        play(episode = 1)
        runCurrent()

        // When
        play(episode = 2)
        runCurrent()

        // Then
        assertEquals(listOf(2), playingRows())
    }

    @Test
    fun `GIVEN an episode playing WHEN it pauses THEN no row is playing`() = runTest {
        // Given
        prepareScenario()
        play(episode = 1)
        runCurrent()

        // When
        controller.setSession(
            session(
                bookId = BookId.GEN,
                episode = 1,
                status = EpisodePlaybackStatusModel.PAUSED,
            ),
        )
        runCurrent()

        // Then
        assertEquals(emptyList(), playingRows())
    }

    @Test
    fun `GIVEN an open episode WHEN tapping its row THEN opens its player and tracks the tap`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        tapRow(number = 1)
        runCurrent()

        // Then
        assertEquals(listOf(openPlayer(episodeNumber = 1)), actions)
        assertEquals(
            listOf(
                clickEvent(
                    episodeNumber = 1,
                    isLocked = false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a locked episode WHEN tapping its row THEN still opens its player and tracks it as locked`() = runTest {
        // Given
        prepareScenario(episodes = genesisEpisodes(isPro = false))
        runCurrent()

        // When
        tapRow(number = 2)
        runCurrent()

        // Then
        assertEquals(listOf(openPlayer(episodeNumber = 2)), actions)
        assertEquals(
            listOf(
                clickEvent(
                    episodeNumber = 2,
                    isLocked = true,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a failed catalog WHEN retrying THEN asks for it again and lists it`() = runTest {
        // Given
        prepareScenario(episodes = failedWatchEpisodes(EpisodeFailureModel.UNAVAILABLE))
        runCurrent()
        val stateBefore = presenter.uiState.value

        // When
        presenter.onEvent(WatchEpisodeListUiEvent.OnRetryClick)
        observer.episodes.value = genesisEpisodes(isPro = true)
        runCurrent()

        // Then
        assertEquals(WatchEpisodeListUiState.Unavailable(WatchEpisodesUnavailableReason.UNAVAILABLE), stateBefore)
        assertEquals(2, observer.collectionCount)
        assertIs<WatchEpisodeListUiState.Loaded>(presenter.uiState.value)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>("episodes_retry_clicked" to mapOf("screen" to "watch_episode_list")),
            trackedEvents,
        )
    }

    private fun play(episode: Int) {
        controller.setSession(
            session(
                bookId = BookId.GEN,
                episode = episode,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )
    }

    private fun tapRow(number: Int) {
        presenter.onEvent(
            WatchEpisodeListUiEvent.OnEpisodeClick(
                bookId = BookId.GEN,
                row = rows().first { row -> row.number == number },
            ),
        )
    }

    private fun rows(): List<WatchEpisodeRowModel> =
        assertIs<WatchEpisodeListUiState.Loaded>(presenter.uiState.value).series.single().rows

    private fun playingRows(): List<Int> = rows()
        .filter { row -> row.status == WatchEpisodeRowStatus.PLAYING }
        .map(WatchEpisodeRowModel::number)

    private fun openPlayer(episodeNumber: Int): WatchEpisodeListUiAction = WatchEpisodeListUiAction.OpenPlayer(
        bookId = BookId.GEN,
        episodeNumber = episodeNumber,
    )

    private fun clickEvent(
        episodeNumber: Int,
        isLocked: Boolean,
    ): Pair<String, Map<String, Any>> = "episode_clicked" to mapOf(
        "book_id" to "gen",
        "episode_number" to episodeNumber,
        "is_locked" to isLocked,
        "source" to "watch_episode_list",
    )

    private fun genesisEpisodes(isPro: Boolean): WatchEpisodesModel = watchEpisodes(
        series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = (0..2).map { number -> episode(number) },
            ),
        ),
        isPro = isPro,
    )

    private fun TestScope.prepareScenario(episodes: WatchEpisodesModel? = genesisEpisodes(isPro = true)) {
        observer = FakeWatchEpisodesObserver(episodes)
        controller = FakeEpisodePlaybackController()
        trackedEvents = mutableListOf()
        presenter = WatchEpisodeListPresenter(
            coroutineScope = backgroundScope,
            observeWatchEpisodes = observer,
            controller = controller,
            watchEpisodeListUiStateMapper = WatchEpisodeListUiStateMapper(
                seriesProgressSummarizer = SeriesProgressSummarizer(),
                languagePicker = EpisodeLanguagePicker(),
            ),
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        actions = mutableListOf<WatchEpisodeListUiAction>().also { collected ->
            backgroundScope.launch { presenter.uiAction.collect(collected::add) }
        }
    }
}
