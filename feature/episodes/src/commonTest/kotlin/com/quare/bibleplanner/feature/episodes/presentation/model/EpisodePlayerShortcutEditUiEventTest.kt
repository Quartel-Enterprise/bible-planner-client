package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodePlayerShortcutEditUiEventTest {
    @Test
    fun `GIVEN a key clicked WHEN reading its analytics THEN tracks the shortcut and not the key`() {
        // Given
        val event = EpisodePlayerShortcutEditUiEvent.OnKeyClick(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            key = "space",
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            EventAnalytics.Track.Automatic(
                name = "episode_player_shortcut_edit_started",
                params = mapOf("shortcut" to "play_pause"),
            ),
            analytics,
        )
    }

    @Test
    fun `GIVEN a new key pressed WHEN reading its analytics THEN the change or the refusal is tracked by hand`() {
        // Given
        val event = EpisodePlayerShortcutEditUiEvent.OnNewKeyPress("x")

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            EventAnalytics.Track.Manual(
                setOf("episode_player_shortcut_changed", "episode_player_shortcut_refused"),
            ),
            analytics,
        )
    }

    @Test
    fun `GIVEN the replace click WHEN reading its analytics THEN the change is tracked by hand`() {
        // Given
        val event = EpisodePlayerShortcutEditUiEvent.OnReplaceClick

        // When
        val analytics = event.analytics

        // Then
        assertEquals(EventAnalytics.Track.Manual("episode_player_shortcut_changed"), analytics)
    }

    @Test
    fun `GIVEN the cancel and the restore clicks WHEN reading their analytics THEN each tracks its own event`() {
        // Given
        val events = listOf(
            EpisodePlayerShortcutEditUiEvent.OnCancelClick,
            EpisodePlayerShortcutEditUiEvent.OnRestoreDefaultsClick,
        )

        // When
        val analytics = events.map { event -> event.analytics }

        // Then
        assertEquals(
            listOf<EventAnalytics>(
                EventAnalytics.Track.Automatic(
                    name = "episode_player_shortcut_edit_cancelled",
                    params = emptyMap(),
                ),
                EventAnalytics.Track.Automatic(
                    name = "episode_player_shortcuts_restored",
                    params = emptyMap(),
                ),
            ),
            analytics,
        )
    }
}
