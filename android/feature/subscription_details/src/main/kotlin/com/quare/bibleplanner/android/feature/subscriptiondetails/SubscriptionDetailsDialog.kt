package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.rememberMediumDateLabel
import com.quare.bibleplanner.android.designsystem.dialog.AppAlertDialog
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchTiming
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsDialog
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement

@Composable
internal fun SubscriptionDetailsDialog(
    state: SubscriptionDetailsUiState.Loaded,
    onEvent: (SubscriptionDetailsUiEvent) -> Unit,
) {
    when (state.dialog) {
        SubscriptionDetailsDialog.CONFIRM_PLAN_SWITCH -> state.planSwitch?.let { planSwitch ->
            ConfirmPlanSwitchDialog(
                state = state,
                planSwitch = planSwitch,
                onEvent = onEvent,
            )
        }

        SubscriptionDetailsDialog.CONFIRM_CANCEL -> ConfirmCancelDialog(
            state = state,
            onEvent = onEvent,
        )

        null -> Unit
    }
}

@Composable
private fun ConfirmPlanSwitchDialog(
    state: SubscriptionDetailsUiState.Loaded,
    planSwitch: PlanSwitchUiModel,
    onEvent: (SubscriptionDetailsUiEvent) -> Unit,
) {
    val toAnnual = planSwitch.targetPlan == ProPlanType.ANNUAL
    val renewal = state.expirationDate?.let { date -> rememberMediumDateLabel(date.date) }.orEmpty()
    AppAlertDialog(
        title = stringResource(
            if (toAnnual) {
                R.string.subscription_details_confirm_switch_annual_title
            } else {
                R.string.subscription_details_confirm_switch_monthly_title
            },
        ),
        confirmText = stringResource(
            if (planSwitch.timing == PlanSwitchTiming.IN_PORTAL) {
                R.string.subscription_details_open_portal
            } else {
                R.string.subscription_details_confirm_change
            },
        ),
        onConfirm = { onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch) },
        dismissText = stringResource(R.string.subscription_details_not_now),
        onDismiss = { onEvent(SubscriptionDetailsUiEvent.OnDialogDismiss) },
        icon = Icons.Outlined.SwapHoriz,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ComparisonLine(
                label = stringResource(R.string.subscription_details_now),
                value = stringResource(state.planType.toPlanNameRes()),
            )
            ComparisonLine(
                label = stringResource(R.string.subscription_details_new_plan),
                value = listOfNotNull(
                    stringResource(planSwitch.targetPlan.toPlanNameRes()),
                    planSwitch.targetPriceText,
                ).joinToString(separator = " · "),
            )
            Text(
                text = when (planSwitch.timing) {
                    PlanSwitchTiming.CHARGED_TODAY_DAYS_ADDED -> stringResource(
                        R.string.subscription_details_confirm_body_charged_today_days_added,
                    )

                    PlanSwitchTiming.CHARGED_TODAY_REST_REFUNDED -> stringResource(
                        R.string.subscription_details_confirm_body_charged_today_rest_refunded,
                    )

                    PlanSwitchTiming.SWITCHED_NOW_BILLED_AT_RENEWAL -> stringResource(
                        R.string.subscription_details_confirm_body_switched_now_billed_at_renewal,
                        renewal,
                    )

                    PlanSwitchTiming.AT_NEXT_RENEWAL -> stringResource(
                        R.string.subscription_details_confirm_body_at_next_renewal,
                        renewal,
                    )

                    PlanSwitchTiming.IN_PORTAL -> stringResource(R.string.subscription_details_confirm_body_portal)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ComparisonLine(
    label: String,
    value: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/*
 * Why: "Keep Pro" is the dialog's main button, and the store's own page or sheet is where the cancellation ends,
 * so the second button names the store it opens.
 */
@Composable
private fun ConfirmCancelDialog(
    state: SubscriptionDetailsUiState.Loaded,
    onEvent: (SubscriptionDetailsUiEvent) -> Unit,
) {
    val isPortal = state.management == SubscriptionManagement.PORTAL
    val isPlay = state.store == PurchaseStore.PLAY_STORE
    AppAlertDialog(
        title = stringResource(R.string.subscription_details_cancel_title),
        confirmText = stringResource(R.string.subscription_details_keep_pro),
        onConfirm = { onEvent(SubscriptionDetailsUiEvent.OnKeepProClick) },
        dismissText = stringResource(
            when {
                isPortal -> R.string.subscription_details_cancel_in_portal
                isPlay -> R.string.subscription_details_cancel_on_google_play
                else -> R.string.subscription_details_cancel_on_app_store
            },
        ),
        onDismiss = { onEvent(SubscriptionDetailsUiEvent.OnConfirmCancel) },
        onDismissRequest = { onEvent(SubscriptionDetailsUiEvent.OnDialogDismiss) },
        icon = Icons.Outlined.WorkspacePremium,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(
                    R.string.subscription_details_cancel_body,
                    state.expirationDate?.let { date -> rememberMediumDateLabel(date.date) }.orEmpty(),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            state.perks.forEach { perk ->
                PerkLine(
                    text = stringResource(perk.toTextRes()),
                    isKept = false,
                )
            }
            PerkLine(
                text = stringResource(R.string.subscription_details_cancel_kept),
                isKept = true,
            )
            Text(
                text = stringResource(
                    when {
                        isPortal -> R.string.subscription_details_cancel_note_portal
                        isPlay -> R.string.subscription_details_cancel_note_google_play
                        else -> R.string.subscription_details_cancel_note_app_store
                    },
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PerkLine(
    text: String,
    isKept: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (isKept) Icons.Rounded.Check else Icons.Rounded.Close,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (isKept) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
