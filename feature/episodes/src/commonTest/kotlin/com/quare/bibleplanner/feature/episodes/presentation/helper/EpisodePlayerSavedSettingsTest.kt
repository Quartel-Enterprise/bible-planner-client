package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodePlayerSavedSettingsTest {
    private val fullScreenKeyClick = EpisodePlayerShortcutEditUiEvent.OnKeyClick(
        shortcut = EpisodePlayerShortcut.FULL_SCREEN,
        key = "f",
    )
    private val fullScreenEdit = EpisodePlayerShortcutEditUiModel(
        shortcut = EpisodePlayerShortcut.FULL_SCREEN,
        key = "f",
        refusal = null,
    )
    private lateinit var settings: EpisodePlayerSavedSettings
    private lateinit var local: MutableStateFlow<EpisodePlayerLocalStateModel>
    private lateinit var isAutoPlaySaved: MutableStateFlow<Boolean>
    private lateinit var isTheaterModeSaved: MutableStateFlow<Boolean>
    private lateinit var savedKeys: MutableSharedFlow<Map<String, List<String>>>
    private lateinit var states: MutableList<EpisodePlayerLocalStateModel>

    @Test
    fun `GIVEN the keys not read yet WHEN they arrive THEN the first state carries them and the saved switches`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario(
                saved = null,
                openSheet = null,
            )
            val statesBeforeRead = states.toList()

            // When
            savedKeys.emit(mapOf("full_screen" to listOf("x")))

            // Then
            assertEquals(emptyList(), statesBeforeRead)
            val state = states.first()
            assertFalse(state.isAutoPlayNextEnabled)
            assertTrue(state.isTheaterModeEnabled)
            assertEquals(listOf("x"), state.fullScreenKeys())
            assertNull(state.shortcutEdit)
        }

    @Test
    fun `GIVEN the shortcuts sheet WHEN clicking a key THEN the state shows the edit`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()

            // When
            settings.onEvent(fullScreenKeyClick)

            // Then
            assertEquals(fullScreenEdit, states.last().shortcutEdit)
        }

    @Test
    fun `GIVEN a key being changed WHEN pressing a free one THEN the state has the new key and no edit`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()
            settings.onEvent(fullScreenKeyClick)

            // When
            settings.onEvent(EpisodePlayerShortcutEditUiEvent.OnNewKeyPress("x"))

            // Then
            assertEquals(listOf("x"), states.last().fullScreenKeys())
            assertNull(states.last().shortcutEdit)
        }

    @Test
    fun `GIVEN a key being changed WHEN the rest of the screen changes THEN keeps the edit`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()
            settings.onEvent(fullScreenKeyClick)

            // When
            local.update { it.copy(isTranscriptOpen = true) }

            // Then
            assertEquals(fullScreenEdit, states.last().shortcutEdit)
        }

    @Test
    fun `GIVEN a key being changed WHEN the sheet closes and opens again THEN shows no edit`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()
            settings.onEvent(fullScreenKeyClick)

            // When
            openSheet(null)
            openSheet(EpisodePlayerSheet.SHORTCUTS)

            // Then
            assertNull(states.last().shortcutEdit)
        }

    @Test
    fun `GIVEN a key being changed WHEN another sheet takes the place of the list THEN forgets the edit`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()
            settings.onEvent(fullScreenKeyClick)

            // When
            openSheet(EpisodePlayerSheet.SETTINGS)

            // Then
            assertNull(states.last().shortcutEdit)
        }

    // Why: a key can still be clicked while the sheet animates out.
    @Test
    fun `GIVEN the shortcuts sheet just closed WHEN a key is clicked THEN shows no edit`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()
            openSheet(null)

            // When
            settings.onEvent(fullScreenKeyClick)

            // Then
            assertNull(states.last().shortcutEdit)
        }

    @Test
    fun `GIVEN autoplay off WHEN turning it on THEN saves only autoplay`() = runTest(UnconfinedTestDispatcher()) {
        // Given
        prepareScenario()

        // When
        settings.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(true))

        // Then
        assertTrue(isAutoPlaySaved.value)
        assertTrue(isTheaterModeSaved.value)
        assertTrue(states.last().isAutoPlayNextEnabled)
    }

    @Test
    fun `GIVEN the theater mode on WHEN turning it off THEN saves only the theater mode`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario()

            // When
            settings.onEvent(EpisodePlayerUiEvent.OnTheaterModeToggle(false))

            // Then
            assertFalse(isTheaterModeSaved.value)
            assertFalse(isAutoPlaySaved.value)
            assertFalse(states.last().isTheaterModeEnabled)
        }

    private fun openSheet(sheet: EpisodePlayerSheet?) {
        local.update { it.copy(openSheet = sheet) }
    }

    private fun EpisodePlayerLocalStateModel.fullScreenKeys(): List<String> =
        shortcuts.first { model -> model.shortcut == EpisodePlayerShortcut.FULL_SCREEN }.keys

    private fun TestScope.prepareScenario(
        saved: Map<String, List<String>>? = emptyMap(),
        openSheet: EpisodePlayerSheet? = EpisodePlayerSheet.SHORTCUTS,
    ) {
        local = MutableStateFlow(
            EpisodePlayerLocalStateModel(
                episodeNumber = 1,
                isAudioOnly = false,
                isTranscriptOpen = false,
                isSubtitlesEnabled = true,
                isSpeakerNameShown = false,
                isAutoPlayNextEnabled = true,
                isTheaterModeEnabled = false,
                openSheet = openSheet,
                countdownSeconds = null,
                hasCheckedPlayback = false,
                celebratedHereEpisodeCount = null,
                shortcuts = emptyList(),
                shortcutEdit = null,
            ),
        )
        isAutoPlaySaved = MutableStateFlow(false)
        isTheaterModeSaved = MutableStateFlow(true)
        savedKeys = MutableSharedFlow(replay = 1)
        saved?.let(savedKeys::tryEmit)
        states = mutableListOf()
        settings = EpisodePlayerSavedSettings(
            audioOnlyChoice = EpisodeAudioOnlyChoice(),
            shortcutEditor = EpisodePlayerShortcutEditor(
                observeEpisodeShortcutKeys = { savedKeys },
                setEpisodeShortcutKeys = savedKeys::emit,
                keysResolver = EpisodePlayerShortcutKeysResolver(hasOwnVolume = true),
                trackEvent = { _, _ -> },
            ),
            observeEpisodeAutoPlayEnabled = { isAutoPlaySaved },
            setEpisodeAutoPlayEnabled = { isEnabled -> isAutoPlaySaved.value = isEnabled },
            observeEpisodeTheaterModeEnabled = { isTheaterModeSaved },
            setEpisodeTheaterModeEnabled = { isEnabled -> isTheaterModeSaved.value = isEnabled },
        )
        backgroundScope.launch { settings.applyTo(local).collect { state -> states += state } }
    }
}
