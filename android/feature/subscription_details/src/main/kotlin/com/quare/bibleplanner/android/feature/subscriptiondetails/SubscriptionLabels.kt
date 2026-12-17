package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.annotation.StringRes
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement

@StringRes
internal fun getPlanTitleRes(state: SubscriptionDetailsUiState.Loaded): Int = if (
    state.management == SubscriptionManagement.GRANTED
) {
    R.string.subscription_details_granted_title
} else {
    when (state.planType) {
        ProPlanType.MONTHLY -> R.string.subscription_details_plan_pro_monthly
        ProPlanType.ANNUAL -> R.string.subscription_details_plan_pro_annual
        ProPlanType.UNKNOWN -> R.string.subscription_details_plan_pro
    }
}

@StringRes
internal fun ProPlanType.toPlanNameRes(): Int = if (this == ProPlanType.ANNUAL) {
    R.string.subscription_details_annual_plan
} else {
    R.string.subscription_details_monthly_plan
}

@StringRes
internal fun PurchaseStore.toLabelRes(): Int = when (this) {
    PurchaseStore.PLAY_STORE -> R.string.subscription_details_store_google_play
    PurchaseStore.APP_STORE -> R.string.subscription_details_store_app_store
    PurchaseStore.WEB -> R.string.subscription_details_store_web
}

@StringRes
internal fun PurchaseStore?.toBilledByRes(): Int? = when (this) {
    PurchaseStore.PLAY_STORE -> R.string.subscription_details_billed_by_google_play
    PurchaseStore.APP_STORE -> R.string.subscription_details_billed_by_app_store
    PurchaseStore.WEB -> R.string.subscription_details_billed_by_website
    null -> null
}
