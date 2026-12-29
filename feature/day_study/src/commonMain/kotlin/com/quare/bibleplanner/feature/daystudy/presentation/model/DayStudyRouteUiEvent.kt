package com.quare.bibleplanner.feature.daystudy.presentation.model

import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface DayStudyRouteUiEvent : UiEvent {
    data object OnRetryClick : DayStudyRouteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.DAY_STUDY_RETRY_CLICKED,
            params = emptyMap(),
        )
    }

    data object OnAskAiClick : DayStudyRouteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.AI_CHAT_ENTRY_CLICKED,
        )
    }

    data class OnReportClick(
        val tab: DayStudyTab,
    ) : DayStudyRouteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.AI_CONTENT_REPORT_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to AiContentSource.DAY_STUDY.key),
        )
    }

    data object OnCardClick : DayStudyRouteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.DAY_STUDY_CARD_CLICKED,
                AnalyticsEventNames.DAY_STUDY_OPENED,
                AnalyticsEventNames.DAY_STUDY_GENERATION_FAILED,
                AnalyticsEventNames.DAY_STUDY_GENERATION_STARTED,
            ),
        )
    }
}
