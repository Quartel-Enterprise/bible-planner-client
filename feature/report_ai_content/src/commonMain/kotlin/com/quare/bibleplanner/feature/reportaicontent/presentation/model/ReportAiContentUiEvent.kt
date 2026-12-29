package com.quare.bibleplanner.feature.reportaicontent.presentation.model

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface ReportAiContentUiEvent : UiEvent {
    data class OnReasonClick(
        val reason: AiContentReportReason,
    ) : ReportAiContentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.AI_CONTENT_REPORT_REASON_SELECTED,
        )
    }

    data class OnCommentChanged(
        val text: String,
    ) : ReportAiContentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: also what sends it again after a failure.
    data object OnSendClick : ReportAiContentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.AI_CONTENT_REPORT_SENT,
                AnalyticsEventNames.AI_CONTENT_REPORT_FAILED,
            ),
        )
    }

    data object OnLoginClick : ReportAiContentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.AI_CONTENT_REPORT_LOGIN_CLICKED,
        )
    }

    data object OnWriteToSupportClick : ReportAiContentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.AI_CONTENT_REPORT_EMAIL_OPENED,
        )
    }

    data object OnCopyAddressClick : ReportAiContentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.AI_CONTENT_REPORT_EMAIL_COPIED,
        )
    }

    data object OnDismiss : ReportAiContentUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.AI_CONTENT_REPORT_DISMISSED,
        )
    }
}
