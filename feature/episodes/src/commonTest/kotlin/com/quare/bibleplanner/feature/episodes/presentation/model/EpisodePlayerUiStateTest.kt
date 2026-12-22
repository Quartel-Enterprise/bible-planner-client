package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.feature.episodes.loadedPlayerState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class EpisodePlayerUiStateTest {
    private lateinit var state: EpisodePlayerUiState.Loaded

    @Test
    fun `GIVEN every shortcut with its default keys WHEN asking for a change THEN there is none`() {
        // Given
        prepareScenario(theaterModeKeys = listOf("t"))

        // When
        val isAnyShortcutChanged = state.isAnyShortcutChanged

        // Then
        assertFalse(isAnyShortcutChanged)
    }

    @Test
    fun `GIVEN a shortcut with another key WHEN asking for a change THEN there is one`() {
        // Given
        prepareScenario(theaterModeKeys = listOf("x"))

        // When
        val isAnyShortcutChanged = state.isAnyShortcutChanged

        // Then
        assertTrue(isAnyShortcutChanged)
    }

    @Test
    fun `GIVEN a shortcut that lost its key WHEN asking for a change THEN there is one`() {
        // Given
        prepareScenario(theaterModeKeys = emptyList())

        // When
        val isAnyShortcutChanged = state.isAnyShortcutChanged

        // Then
        assertTrue(isAnyShortcutChanged)
    }

    private fun prepareScenario(theaterModeKeys: List<String>) {
        state = loadedPlayerState().copy(
            shortcuts = EpisodePlayerShortcut.entries.map { shortcut ->
                EpisodePlayerShortcutUiModel(
                    shortcut = shortcut,
                    keys = if (shortcut ==
                        EpisodePlayerShortcut.THEATER_MODE
                    ) {
                        theaterModeKeys
                    } else {
                        shortcut.defaultKeys
                    },
                )
            },
        )
    }
}
