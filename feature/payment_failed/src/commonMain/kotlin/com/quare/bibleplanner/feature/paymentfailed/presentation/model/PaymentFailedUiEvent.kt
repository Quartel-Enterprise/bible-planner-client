package com.quare.bibleplanner.feature.paymentfailed.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface PaymentFailedUiEvent : UiEvent {
    // Why: tracked in the ViewModel, with the store of the subscription. With no payment page, it opens the subscription's.
    data object OnUpdatePaymentClick : PaymentFailedUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PAYMENT_FAILED_UPDATE_CLICKED,
        )
    }

    // Why: tracked in the ViewModel, only for the first time the notice is left.
    data object OnDismiss : PaymentFailedUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PAYMENT_FAILED_NOTICE_DISMISSED,
        )
    }
}
