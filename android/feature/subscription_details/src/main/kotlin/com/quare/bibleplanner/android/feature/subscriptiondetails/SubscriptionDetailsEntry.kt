package com.quare.bibleplanner.android.feature.subscriptiondetails

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.getProfileDetailPane
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.model.route.getLandscapeDialogPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanChangeMessage
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiAction
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel.SubscriptionDetailsViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

// Why: like the account's page, a sheet over the Profile on a phone and the panel beside it on a wide screen.
internal fun SubscriptionDetailsNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane() + getLandscapeDialogPane() + getProfileDetailPane(route = this),
) {
    val viewModel = koinViewModel<SubscriptionDetailsViewModel>()
    val appSnackbarController = koinInject<AppSnackbarController>()
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            // Why: openUri throws when nothing on the device opens the page, such as a profile with no browser.
            is SubscriptionDetailsUiAction.OpenLink -> runCatching { uriHandler.openUri(uiAction.url) }

            // Why: only an Apple device sells through the App Store, so Android never gets it.
            SubscriptionDetailsUiAction.OpenAppleSubscriptions -> Unit

            is SubscriptionDetailsUiAction.ShowPlanChangeMessage -> appSnackbarController.show(
                AppSnackbarMessage.Text(
                    text = context.toPlanChangeText(uiAction),
                    isDismissible = true,
                ),
            )
        }
    }
    ExpressiveTheme {
        SubscriptionDetailsContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
            onClose = { viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss) },
        )
    }
}

private fun Context.toPlanChangeText(action: SubscriptionDetailsUiAction.ShowPlanChangeMessage): String {
    val isAnnual = action.plan == ProPlanType.ANNUAL
    return when (action.message) {
        PlanChangeMessage.CHARGED_TODAY -> getString(R.string.subscription_details_message_charged_today)

        PlanChangeMessage.BILLED_FROM_RENEWAL -> getString(
            R.string.subscription_details_message_billed_from_renewal,
            action.date?.let { date -> formatMediumDate(date) }.orEmpty(),
        )

        PlanChangeMessage.STARTS_AT_RENEWAL -> getString(
            R.string.subscription_details_message_starts_at_renewal,
            action.date?.let { date -> formatMediumDate(date) }.orEmpty(),
        )

        PlanChangeMessage.SWITCHED_TO_MONTHLY -> getString(R.string.subscription_details_message_switched_monthly)

        PlanChangeMessage.UNDONE -> getString(
            if (isAnnual) {
                R.string.subscription_details_message_undone_annual
            } else {
                R.string.subscription_details_message_undone_monthly
            },
        )

        PlanChangeMessage.FAILED -> getString(R.string.subscription_details_message_failed)
    }
}
