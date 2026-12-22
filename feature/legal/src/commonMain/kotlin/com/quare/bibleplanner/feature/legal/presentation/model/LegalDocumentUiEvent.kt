package com.quare.bibleplanner.feature.legal.presentation.model

import com.quare.bibleplanner.core.legal.domain.model.LegalLink
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface LegalDocumentUiEvent : UiEvent {
    data object OnBackClicked : LegalDocumentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.LEGAL_DOCUMENT_BACK_CLICKED,
        )
    }

    // Why: tracked in the ViewModel, only when the tap really asks for the text again.
    data object OnRetryClicked : LegalDocumentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.LEGAL_DOCUMENT_RETRY_CLICKED,
        )
    }

    // Why: tracked in the ViewModel, which tells the kind of link and never its address.
    data class OnLinkClicked(
        val link: LegalLink,
    ) : LegalDocumentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.LEGAL_DOCUMENT_LINK_CLICKED,
        )
    }
}
