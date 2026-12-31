package com.quare.bibleplanner.feature.bookfinale.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface BookFinaleUiEvent : UiEvent {
    // Why: the drawing ended, or had nothing to move, and then the finale counts as seen.
    data object OnFinaleEnd : BookFinaleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: the cover couldn't be drawn, so closing the sheet must not count the finale as seen.
    data object OnCoverFail : BookFinaleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: plays the finale again, and does nothing before it was seen.
    data object OnCoverClick : BookFinaleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_FINALE_REPLAYED,
        )
    }

    data object OnContinueClick : BookFinaleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_FINALE_CONTINUE_CLICKED,
        )
    }

    // Why: every other way to close it: the X, a swipe, a tap outside, Escape.
    data object OnDismiss : BookFinaleUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_FINALE_DISMISSED,
        )
    }
}
