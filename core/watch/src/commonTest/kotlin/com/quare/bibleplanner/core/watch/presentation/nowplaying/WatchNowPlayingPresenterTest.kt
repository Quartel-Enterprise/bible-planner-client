package com.quare.bibleplanner.core.watch.presentation.nowplaying

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.fake.dayLocation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchNowPlayingPresenterTest {
    private val chapter = WatchNowPlayingModel.Listening(
        title = "Genesis 1",
        isPlaying = true,
        day = dayLocation(
            weekNumber = 1,
            dayNumber = 1,
        ),
        rowIndex = 0,
    )
    private val episode = WatchNowPlayingModel.Episode(
        title = "Episode 2",
        isPlaying = false,
        bookId = BookId.GEN,
        episodeNumber = 2,
    )

    private lateinit var nowPlaying: MutableStateFlow<WatchNowPlayingModel?>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var presenter: WatchNowPlayingPresenter
    private lateinit var actions: MutableList<WatchNowPlayingUiAction>

    @Test
    fun `GIVEN a chapter playing WHEN opening the app THEN shows it`() = runTest {
        // Given
        prepareScenario(playing = chapter)

        // When
        runCurrent()

        // Then
        assertEquals<WatchNowPlayingModel?>(chapter, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a chapter shown WHEN it stops THEN shows nothing`() = runTest {
        // Given
        prepareScenario(playing = chapter)
        runCurrent()

        // When
        nowPlaying.value = null
        runCurrent()

        // Then
        assertNull(presenter.uiState.value)
    }

    @Test
    fun `GIVEN a chapter playing WHEN tapping it THEN opens its player and tracks it`() = runTest {
        // Given
        prepareScenario(playing = chapter)
        runCurrent()

        // When
        presenter.onEvent(WatchNowPlayingUiEvent.OnClick)
        runCurrent()

        // Then
        assertEquals(listOf(openPlayer(chapter)), actions)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                "chapter_listening_player_opened" to mapOf("source" to "watch_home"),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode paused WHEN tapping it THEN opens its player and tracks it`() = runTest {
        // Given
        prepareScenario(playing = episode)
        runCurrent()

        // When
        presenter.onEvent(WatchNowPlayingUiEvent.OnClick)
        runCurrent()

        // Then
        assertEquals(listOf(openPlayer(episode)), actions)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                "episode_mini_player_clicked" to mapOf(
                    "book_id" to "gen",
                    "episode_number" to 2,
                    "target" to "player",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN nothing playing WHEN tapping THEN opens and tracks nothing`() = runTest {
        // Given
        prepareScenario(playing = null)
        runCurrent()

        // When
        presenter.onEvent(WatchNowPlayingUiEvent.OnClick)
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the app just starting WHEN the system asks for the player THEN opens it and tracks nothing`() = runTest {
        // Given
        // With no runCurrent, so nothing reached the state yet.
        prepareScenario(playing = episode)

        // When
        presenter.onEvent(WatchNowPlayingUiEvent.OnSystemRequest)
        runCurrent()

        // Then
        assertEquals(listOf(openPlayer(episode)), actions)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a player that just stopped WHEN the system asks for it THEN opens nothing`() = runTest {
        // Given
        // The state still holds the chapter: only the player knows that it stopped.
        prepareScenario(playing = chapter)
        runCurrent()
        nowPlaying.value = null

        // When
        presenter.onEvent(WatchNowPlayingUiEvent.OnSystemRequest)
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a request made with no screen to answer it WHEN one appears THEN still opens the player`() = runTest {
        // Given
        prepareScenario(
            playing = chapter,
            isScreenCollecting = false,
        )
        presenter.onEvent(WatchNowPlayingUiEvent.OnSystemRequest)
        runCurrent()

        // When
        val action = presenter.uiAction.first()

        // Then
        assertEquals(openPlayer(chapter), action)
    }

    private fun openPlayer(nowPlaying: WatchNowPlayingModel): WatchNowPlayingUiAction =
        WatchNowPlayingUiAction.OpenPlayer(nowPlaying)

    private fun TestScope.prepareScenario(
        playing: WatchNowPlayingModel?,
        isScreenCollecting: Boolean = true,
    ) {
        nowPlaying = MutableStateFlow(playing)
        trackedEvents = mutableListOf()
        actions = mutableListOf()
        presenter = WatchNowPlayingPresenter(
            coroutineScope = backgroundScope,
            observeWatchNowPlaying = { nowPlaying },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        if (isScreenCollecting) {
            backgroundScope.launch { presenter.uiAction.collect(actions::add) }
            backgroundScope.launch { presenter.uiState.collect() }
        }
    }
}
