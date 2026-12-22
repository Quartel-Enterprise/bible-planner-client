package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.TimelineFrameModel
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.loadedPlayerState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedChangeSource
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class EpisodePlayerShortcutActionsTest {
    private val skipShortcuts = listOf(
        EpisodePlayerShortcut.SKIP_BACKWARD_SHORT,
        EpisodePlayerShortcut.SKIP_FORWARD_SHORT,
        EpisodePlayerShortcut.SKIP_BACKWARD,
        EpisodePlayerShortcut.SKIP_FORWARD,
    )
    private val seekShortcuts = listOf(
        EpisodePlayerShortcut.SEEK_TO_START,
        EpisodePlayerShortcut.SEEK_TO_END,
    )
    private val platformShortcuts = listOf(
        EpisodePlayerShortcut.FULL_SCREEN,
        EpisodePlayerShortcut.MINIMIZE,
        EpisodePlayerShortcut.MUTE,
        EpisodePlayerShortcut.VOLUME_UP,
        EpisodePlayerShortcut.VOLUME_DOWN,
    )
    private val emptyFrame = TimelineFrameModel(
        scenes = emptyList(),
        elements = emptyList(),
        cue = null,
        speakerId = null,
        lineNumber = null,
    )
    private lateinit var shortcutActions: EpisodePlayerShortcutActions
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var sentEvents: MutableList<EpisodePlayerUiEvent>

    @BeforeTest
    fun setUp() {
        trackedEvents = mutableListOf()
        sentEvents = mutableListOf()
        shortcutActions = EpisodePlayerShortcutActions(
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
        )
    }

    @Test
    fun `GIVEN the episode playing WHEN pressing play pause THEN sends the event of the play button`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.PLAYING)

        // When
        press(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            state = state,
        )

        // Then
        assertSent(EpisodePlayerUiEvent.OnPlayPauseClick)
    }

    @Test
    fun `GIVEN the episode paused WHEN pressing play pause THEN sends the event of the play button`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.PAUSED)

        // When
        press(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            state = state,
        )

        // Then
        assertSent(EpisodePlayerUiEvent.OnPlayPauseClick)
    }

    @Test
    fun `GIVEN the episode ended WHEN pressing play pause THEN listens again`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.ENDED)

        // When
        press(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            state = state,
        )

        // Then
        assertSent(EpisodePlayerUiEvent.OnReplayClick)
    }

    @Test
    fun `GIVEN the episode failed WHEN pressing play pause THEN tries again`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.FAILED)

        // When
        press(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            state = state,
        )

        // Then
        assertSent(EpisodePlayerUiEvent.OnRetryClick)
    }

    @Test
    fun `GIVEN the first load with nothing on screen WHEN pressing play pause THEN sends nothing`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.LOADING).copy(frame = null)

        // When
        press(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            state = state,
        )

        // Then
        assertTrue(sentEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode loading over a frame WHEN pressing play pause THEN sends the event of the play button`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.LOADING).copy(frame = emptyFrame)

        // When
        press(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            state = state,
        )

        // Then
        assertSent(EpisodePlayerUiEvent.OnPlayPauseClick)
    }

    @Test
    fun `GIVEN the episode playing WHEN pressing each skip THEN sends 5 s for the short ones and 10 s for the long`() {
        // Given
        val shortcuts = skipShortcuts

        // When
        shortcuts.forEach(::press)

        // Then
        assertEquals(
            listOf<EpisodePlayerUiEvent>(
                skipBy(-5),
                skipBy(5),
                skipBy(-10),
                skipBy(10),
            ),
            sentEvents,
        )
    }

    @Test
    fun `GIVEN the episode playing WHEN holding a skip THEN sends each repeat as a repeat`() {
        // Given
        val shortcut = EpisodePlayerShortcut.SKIP_FORWARD_SHORT

        // When
        press(shortcut)
        repeat(2) { hold(shortcut) }

        // Then
        val repeatedSkip = EpisodePlayerUiEvent.OnSkipBy(
            seconds = 5,
            isRepeat = true,
        )
        assertEquals(listOf<EpisodePlayerUiEvent>(skipBy(5), repeatedSkip, repeatedSkip), sentEvents)
    }

    @Test
    fun `GIVEN the episode playing WHEN pressing start THEN seeks to 0`() {
        // Given
        val shortcut = EpisodePlayerShortcut.SEEK_TO_START

        // When
        press(shortcut)

        // Then
        assertSent(EpisodePlayerUiEvent.OnSeek(positionSeconds = 0.0))
    }

    @Test
    fun `GIVEN an episode of 600 s WHEN pressing end THEN seeks to 600 s`() {
        // Given
        val shortcut = EpisodePlayerShortcut.SEEK_TO_END

        // When
        press(shortcut)

        // Then
        assertSent(EpisodePlayerUiEvent.OnSeek(positionSeconds = 600.0))
    }

    @Test
    fun `GIVEN an episode of 600 s WHEN pressing each percent key THEN seeks to that share of it`() {
        // Given
        val percents = 0..90 step 10

        // When
        percents.forEach(::pressPercent)

        // Then
        assertEquals<List<EpisodePlayerUiEvent>>(
            listOf(0.0, 60.0, 120.0, 180.0, 240.0, 300.0, 360.0, 420.0, 480.0, 540.0)
                .map { seconds -> EpisodePlayerUiEvent.OnSeek(positionSeconds = seconds) },
            sentEvents,
        )
    }

    @Test
    fun `GIVEN the episode loading over a frame WHEN pressing skips and seeks THEN sends nothing`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.LOADING).copy(frame = emptyFrame)

        // When
        pressSkipsAndSeeks(state)

        // Then
        assertTrue(sentEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode failed WHEN pressing skips and seeks THEN sends nothing`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.FAILED)

        // When
        pressSkipsAndSeeks(state)

        // Then
        assertTrue(sentEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode ended WHEN pressing start THEN seeks as the seek bar still does`() {
        // Given
        val state = stateWith(EpisodePlayerStatus.ENDED)

        // When
        press(
            shortcut = EpisodePlayerShortcut.SEEK_TO_START,
            state = state,
        )

        // Then
        assertSent(EpisodePlayerUiEvent.OnSeek(positionSeconds = 0.0))
    }

    @Test
    fun `GIVEN slower and faster steps WHEN pressing slower and faster THEN sends the steps of the speed panel`() {
        // Given
        val state = stateWithSpeedSteps(
            slower = 1.2f,
            faster = 1.3f,
        )

        // When
        press(
            shortcut = EpisodePlayerShortcut.SLOWER,
            state = state,
        )
        press(
            shortcut = EpisodePlayerShortcut.FASTER,
            state = state,
        )

        // Then
        assertEquals(
            listOf<EpisodePlayerUiEvent>(
                speedStep(1.2f),
                speedStep(1.3f),
            ),
            sentEvents,
        )
    }

    @Test
    fun `GIVEN the slowest speed WHEN pressing slower THEN sends nothing`() {
        // Given
        val state = stateWithSpeedSteps(
            slower = null,
            faster = 0.3f,
        )

        // When
        press(
            shortcut = EpisodePlayerShortcut.SLOWER,
            state = state,
        )

        // Then
        assertTrue(sentEvents.isEmpty())
    }

    @Test
    fun `GIVEN the fastest speed WHEN pressing faster THEN sends nothing`() {
        // Given
        val state = stateWithSpeedSteps(
            slower = 1.95f,
            faster = null,
        )

        // When
        press(
            shortcut = EpisodePlayerShortcut.FASTER,
            state = state,
        )

        // Then
        assertTrue(sentEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode playing WHEN pressing previous and next THEN sends the events of their buttons`() {
        // Given
        val shortcuts = listOf(
            EpisodePlayerShortcut.PREVIOUS_EPISODE,
            EpisodePlayerShortcut.NEXT_EPISODE,
        )

        // When
        shortcuts.forEach(::press)

        // Then
        assertEquals(
            listOf(
                EpisodePlayerUiEvent.OnPreviousEpisodeClick,
                EpisodePlayerUiEvent.OnNextEpisodeClick,
            ),
            sentEvents,
        )
    }

    @Test
    fun `GIVEN theater mode subtitles and transcript off WHEN pressing their keys THEN turns each on`() {
        // Given
        val state = loadedPlayerState().copy(
            isTheaterModeEnabled = false,
            isSubtitlesEnabled = false,
            isTranscriptOpen = false,
        )

        // When
        pressToggles(state)

        // Then
        assertEquals(
            listOf(
                EpisodePlayerUiEvent.OnTheaterModeToggle(isEnabled = true),
                EpisodePlayerUiEvent.OnSubtitlesToggle(isEnabled = true),
                EpisodePlayerUiEvent.OnTranscriptOpen,
            ),
            sentEvents,
        )
    }

    @Test
    fun `GIVEN theater mode subtitles and transcript on WHEN pressing their keys THEN turns each off`() {
        // Given
        val state = loadedPlayerState().copy(
            isTheaterModeEnabled = true,
            isSubtitlesEnabled = true,
            isTranscriptOpen = true,
        )

        // When
        pressToggles(state)

        // Then
        assertEquals(
            listOf(
                EpisodePlayerUiEvent.OnTheaterModeToggle(isEnabled = false),
                EpisodePlayerUiEvent.OnSubtitlesToggle(isEnabled = false),
                EpisodePlayerUiEvent.OnTranscriptClose,
            ),
            sentEvents,
        )
    }

    @Test
    fun `GIVEN the episode playing WHEN pressing the shortcuts list THEN opens the shortcuts sheet`() {
        // Given
        val shortcut = EpisodePlayerShortcut.SHORTCUTS_LIST

        // When
        press(shortcut)

        // Then
        assertSent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SHORTCUTS))
    }

    @Test
    fun `GIVEN the shortcuts the platform does WHEN pressing them THEN counts each and sends nothing`() {
        // Given
        val shortcuts = platformShortcuts

        // When
        shortcuts.forEach(::press)

        // Then
        assertTrue(sentEvents.isEmpty())
        assertEquals(
            listOf(
                shortcutUsed("full_screen"),
                shortcutUsed("minimize"),
                shortcutUsed("mute"),
                shortcutUsed("volume_up"),
                shortcutUsed("volume_down"),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN every shortcut but the skips and the volume WHEN their key repeats THEN neither sends nor counts`() {
        // Given
        val shortcuts = EpisodePlayerShortcut.entries - skipShortcuts.toSet() - setOf(
            EpisodePlayerShortcut.VOLUME_UP,
            EpisodePlayerShortcut.VOLUME_DOWN,
        )

        // When
        shortcuts.forEach(::hold)

        // Then
        assertTrue(sentEvents.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN no episode loaded WHEN pressing any key THEN neither sends nor counts`() {
        // Given
        val states = listOf(
            EpisodePlayerUiState.Loading(isTheaterModeEnabled = false),
            EpisodePlayerUiState.Stopped(
                bookName = "Genesis",
                episodeNumber = 1,
                title = "Episode 1",
                isTheaterModeEnabled = false,
            ),
        )

        // When
        states.forEach { state ->
            EpisodePlayerShortcut.entries.forEach { shortcut ->
                press(
                    shortcut = shortcut,
                    state = state,
                )
            }
            pressPercent(
                percent = 50,
                state = state,
            )
        }

        // Then
        assertTrue(sentEvents.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a shortcut already used WHEN pressing it again and another THEN counts each only once`() {
        // Given
        press(EpisodePlayerShortcut.SKIP_FORWARD_SHORT)

        // When
        press(EpisodePlayerShortcut.SKIP_FORWARD_SHORT)
        hold(EpisodePlayerShortcut.SKIP_FORWARD_SHORT)
        press(EpisodePlayerShortcut.PLAY_PAUSE)

        // Then
        assertEquals(
            listOf(
                shortcutUsed("skip_forward_short"),
                shortcutUsed("play_pause"),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the episode playing WHEN pressing several percent keys THEN counts them once together`() {
        // Given
        val percents = listOf(30, 60, 90)

        // When
        percents.forEach(::pressPercent)

        // Then
        assertEquals(listOf(shortcutUsed("seek_to_percent")), trackedEvents)
    }

    private fun press(
        shortcut: EpisodePlayerShortcut,
        state: EpisodePlayerUiState = loadedPlayerState(),
    ) {
        shortcutActions.onShortcutPress(
            shortcut = shortcut,
            isRepeat = false,
            state = state,
            send = sentEvents::add,
        )
    }

    private fun hold(shortcut: EpisodePlayerShortcut) {
        shortcutActions.onShortcutPress(
            shortcut = shortcut,
            isRepeat = true,
            state = loadedPlayerState(),
            send = sentEvents::add,
        )
    }

    private fun pressPercent(
        percent: Int,
        state: EpisodePlayerUiState = loadedPlayerState(),
    ) {
        shortcutActions.onPercentPress(
            percent = percent,
            state = state,
            send = sentEvents::add,
        )
    }

    private fun pressSkipsAndSeeks(state: EpisodePlayerUiState) {
        (skipShortcuts + seekShortcuts).forEach { shortcut ->
            press(
                shortcut = shortcut,
                state = state,
            )
        }
        pressPercent(
            percent = 50,
            state = state,
        )
    }

    private fun pressToggles(state: EpisodePlayerUiState) {
        listOf(
            EpisodePlayerShortcut.THEATER_MODE,
            EpisodePlayerShortcut.SUBTITLES,
            EpisodePlayerShortcut.TRANSCRIPT,
        ).forEach { shortcut ->
            press(
                shortcut = shortcut,
                state = state,
            )
        }
    }

    private fun assertSent(event: EpisodePlayerUiEvent) {
        assertEquals(listOf(event), sentEvents)
    }

    private fun stateWith(status: EpisodePlayerStatus): EpisodePlayerUiState.Loaded =
        loadedPlayerState().copy(status = status)

    private fun stateWithSpeedSteps(
        slower: Float?,
        faster: Float?,
    ): EpisodePlayerUiState.Loaded {
        val state = loadedPlayerState()
        return state.copy(
            speedControl = state.speedControl.copy(
                slower = slower,
                faster = faster,
            ),
        )
    }

    private fun skipBy(seconds: Int): EpisodePlayerUiEvent = EpisodePlayerUiEvent.OnSkipBy(
        seconds = seconds,
        isRepeat = false,
    )

    private fun speedStep(speed: Float): EpisodePlayerUiEvent = EpisodePlayerUiEvent.OnSpeedChange(
        speed = speed,
        source = EpisodeSpeedChangeSource.STEP,
    )

    private fun shortcutUsed(shortcut: String): Pair<String, Map<String, Any>> =
        "episode_player_shortcut_used" to mapOf("shortcut" to shortcut)
}
