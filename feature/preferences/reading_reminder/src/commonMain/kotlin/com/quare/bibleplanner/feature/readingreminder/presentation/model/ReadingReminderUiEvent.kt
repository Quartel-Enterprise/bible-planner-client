package com.quare.bibleplanner.feature.readingreminder.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface ReadingReminderUiEvent : UiEvent {
    // Why: tracked once it is known whether the reminder is on, since the system may refuse the notifications.
    data class OnToggleClick(
        val isNewValueOn: Boolean,
    ) : ReadingReminderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.READING_REMINDER_TOGGLED,
        )
    }

    data object OnTimeClick : ReadingReminderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READING_REMINDER_TIME_CLICKED,
            params = emptyMap(),
        )
    }

    data class OnTimeSelected(
        val hour: Int,
        val minute: Int,
    ) : ReadingReminderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READING_REMINDER_TIME_CHANGED,
            params = mapOf(AnalyticsParams.HOUR to hour),
        )
    }

    data object OnTimePickerDismiss : ReadingReminderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READING_REMINDER_TIME_DISMISSED,
            params = emptyMap(),
        )
    }

    data object OnOpenSettingsClick : ReadingReminderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READING_REMINDER_SETTINGS_CLICKED,
            params = emptyMap(),
        )
    }

    // Why: not a tap: the screen is in front again, perhaps back from the system settings.
    data object OnResume : ReadingReminderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnDismiss : ReadingReminderUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READING_REMINDER_DISMISSED,
            params = emptyMap(),
        )
    }
}
