package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface SubscriptionDetailsUiEvent : UiEvent {
    // Why: tracked in the ViewModel, only for the first time the screen is left.
    data object Dismiss : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED,
        )
    }

    /*
     * Why: tracked in the ViewModel, with the store of the subscription, only when a page opens. It opens the page of
     * the store or portal that manages a subscription this app can't change, and reactivates a canceled one.
     */
    data object OnManageSubscriptionClick : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED,
        )
    }

    // Why: tracked in the ViewModel, with the store of the subscription, only when its payment page opens.
    data object OnUpdatePaymentClick : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PAYMENT_FAILED_UPDATE_CLICKED,
        )
    }

    // Why: tracked in the ViewModel, with the plan it switches to, only when there is one to switch to.
    data object OnSwitchPlanClick : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CLICKED,
        )
    }

    // Why: tracked in the ViewModel with the plan and the store, and again with the store's outcome once it answers.
    data object OnConfirmPlanSwitch : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CONFIRMED,
                AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_COMPLETED,
            ),
        )
    }

    // Why: tracked in the ViewModel, with the plan kept, once the store took it back.
    data object OnUndoPlanChangeClick : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_PLAN_CHANGE_UNDONE,
        )
    }

    // Why: tracked in the ViewModel, with the plan, only when the confirmation opens.
    data object OnCancelSubscriptionClick : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_CANCEL_CLICKED,
        )
    }

    // Why: tracked in the ViewModel, with the store whose page or sheet finishes the cancellation.
    data object OnConfirmCancel : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_CANCEL_CONFIRMED,
        )
    }

    // Why: "Keep Pro" in the cancel confirmation, the retention the confirmation is for; tracked in the ViewModel.
    data object OnKeepProClick : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_CANCEL_KEPT,
        )
    }

    // Why: tracked in the ViewModel, with the confirmation it closes, only while one is open.
    data object OnDialogDismiss : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_CONFIRMATION_DISMISSED,
        )
    }

    // Why: tracked in the ViewModel, only for the first tap: the page leaves, and a repeat tap must not count twice.
    data object OnSeeProClick : SubscriptionDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SUBSCRIPTION_DETAILS_SEE_PRO_CLICKED,
        )
    }
}
