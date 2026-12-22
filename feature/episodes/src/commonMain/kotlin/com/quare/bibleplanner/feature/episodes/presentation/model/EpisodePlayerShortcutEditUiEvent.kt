package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

// Why: changing the player's keys in their list, all of it handled by EpisodePlayerShortcutEditor.
sealed interface EpisodePlayerShortcutEditUiEvent : EpisodePlayerSavedUiEvent {
    // Why: key is the one to change, null for an empty slot of the shortcut.
    data class OnKeyClick(
        val shortcut: EpisodePlayerShortcut,
        val key: String?,
    ) : EpisodePlayerShortcutEditUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_EDIT_STARTED,
            params = mapOf(AnalyticsParams.SHORTCUT to shortcut.key),
        )
    }

    // Why: null is a key that has no name, one the player can't use; whether the key is free is only known here.
    data class OnNewKeyPress(
        val key: String?,
    ) : EpisodePlayerShortcutEditUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_CHANGED,
                AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_REFUSED,
            ),
        )
    }

    // Why: takes the key from the shortcut it conflicts with.
    data object OnReplaceClick : EpisodePlayerShortcutEditUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_CHANGED,
        )
    }

    data object OnCancelClick : EpisodePlayerShortcutEditUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_EDIT_CANCELLED,
            params = emptyMap(),
        )
    }

    data object OnRestoreDefaultsClick : EpisodePlayerShortcutEditUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SHORTCUTS_RESTORED,
            params = emptyMap(),
        )
    }
}
