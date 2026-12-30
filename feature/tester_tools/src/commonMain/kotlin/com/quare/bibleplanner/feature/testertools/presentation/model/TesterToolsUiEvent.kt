package com.quare.bibleplanner.feature.testertools.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota

/*
 * Why: none is tracked, since only a debug build with the developers' secret opens this screen and no click here is
 * one of a person who uses the app.
 */
sealed interface TesterToolsUiEvent : UiEvent {
    data class OnResetClick(
        val quota: TesterQuota,
    ) : TesterToolsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnExhaustClick(
        val quota: TesterQuota,
    ) : TesterToolsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnResetAllClick : TesterToolsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnRetryClick : TesterToolsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnDismiss : TesterToolsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }
}
