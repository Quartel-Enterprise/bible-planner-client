package com.quare.bibleplanner.feature.login.presentation.model

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

sealed interface LoginUiEvent : UiEvent {
    data object DismissClick : LoginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.LOGIN_SHEET_DISMISSED,
            params = mapOf(AnalyticsParams.METHOD to "close_button"),
        )
    }

    data object NotNowClick : LoginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.LOGIN_SHEET_DISMISSED,
            params = mapOf(AnalyticsParams.METHOD to "not_now"),
        )
    }

    data object AddGoogleAccountConfirmClick : LoginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.GOOGLE_ACCOUNT_ADD_CONFIRMED,
            params = emptyMap(),
        )
    }

    data object DismissAddGoogleAccountDialog : LoginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.GOOGLE_ACCOUNT_ADD_DECLINED,
            params = emptyMap(),
        )
    }

    data class SocialLoginClick(
        val provider: LoginProvider,
    ) : LoginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.LOGIN_STARTED,
            params = mapOf(AnalyticsParams.METHOD to provider.name.lowercase()),
        )
    }

    // Why: tracked in the ViewModel, only when the tap really opens the text. The web links to the site's pages.
    data class LegalLinkClick(
        val page: LegalPage,
    ) : LoginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.LOGIN_LEGAL_LINK_CLICKED,
        )
    }

    data class SocialAuthResult(
        val provider: LoginProvider,
        val result: SocialSignInResult,
    ) : LoginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.LOGIN,
                AnalyticsEventNames.SIGN_UP,
                AnalyticsEventNames.LOGIN_CANCELLED,
                AnalyticsEventNames.LOGIN_FAILED,
            ),
        )
    }

    // Why: only a debug build offers it, and what a developer does there says nothing about the people who use the app.
    data class TestAccountClick(
        val account: TestAccount,
    ) : LoginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }
}
