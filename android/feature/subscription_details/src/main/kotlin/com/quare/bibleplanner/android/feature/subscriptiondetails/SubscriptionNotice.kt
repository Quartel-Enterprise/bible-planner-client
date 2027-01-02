package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.rememberMediumDateLabel
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.FailedPaymentUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement

/*
 * Why: what the subscriber needs to know before the plan options: a change waiting for the renewal, a canceled plan
 * that can come back, and, for a subscription this app can't change, where it can be.
 */
@Composable
internal fun SubscriptionNoticeSection(
    state: SubscriptionDetailsUiState.Loaded,
    onEvent: (SubscriptionDetailsUiEvent) -> Unit,
) {
    val isManagedHere = state.management == SubscriptionManagement.IN_APP ||
        state.management == SubscriptionManagement.PORTAL
    val canAct = !state.isOffline && !state.isBusy
    if (state.isOffline && isManagedHere) {
        NoticeCard(
            icon = Icons.Outlined.WifiOff,
            text = stringResource(R.string.subscription_details_offline_banner),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            action = null,
        )
    }
    state.failedPayment?.let { failedPayment ->
        PaymentFailedSection(
            failedPayment = failedPayment,
            isProEnded = false,
            isEnabled = canAct,
            onUpdateClick = { onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick) },
        )
    }
    state.pendingChange?.let { change ->
        val date = rememberMediumDateLabel(change.effectiveDate.date)
        NoticeCard(
            icon = Icons.Outlined.Schedule,
            text = stringResource(
                if (change.targetPlan == ProPlanType.ANNUAL) {
                    R.string.subscription_details_pending_banner_annual
                } else {
                    R.string.subscription_details_pending_banner_monthly
                },
                date,
            ),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            action = NoticeAction(
                label = stringResource(R.string.subscription_details_undo_change),
                isEnabled = canAct,
                onClick = { onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick) },
            ),
        )
    }
    if (isCanceled(state) && isManagedHere) {
        state.expirationDate?.let { expiration ->
            NoticeCard(
                icon = Icons.Outlined.Info,
                text = stringResource(
                    R.string.subscription_details_canceled_banner,
                    rememberMediumDateLabel(expiration.date),
                ),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                action = null,
            )
        }
        PrimaryPageButton(
            label = stringResource(R.string.subscription_details_reactivate),
            isEnabled = canAct,
            onClick = { onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick) },
        )
    }
    ElsewhereNoticeSection(
        state = state,
        onManageClick = { onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick) },
    )
}

@Composable
internal fun PaymentFailedSection(
    failedPayment: FailedPaymentUiModel,
    isProEnded: Boolean,
    isEnabled: Boolean,
    onUpdateClick: () -> Unit,
) {
    val endDate = failedPayment.proEndDate
    NoticeCard(
        icon = Icons.Outlined.ErrorOutline,
        text = when {
            isProEnded -> stringResource(R.string.subscription_details_payment_failed_ended)

            endDate == null -> stringResource(R.string.subscription_details_payment_failed_keep)

            else -> stringResource(
                R.string.subscription_details_payment_failed_until,
                rememberMediumDateLabel(endDate.date),
            )
        },
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        action = null,
    )
    if (failedPayment.hasPaymentPage) {
        PrimaryPageButton(
            label = stringResource(R.string.subscription_details_update_payment),
            isEnabled = isEnabled,
            onClick = onUpdateClick,
        )
    }
}

@Composable
private fun ElsewhereNoticeSection(
    state: SubscriptionDetailsUiState.Loaded,
    onManageClick: () -> Unit,
) {
    val (textRes, buttonRes) = when (state.management) {
        SubscriptionManagement.GRANTED -> R.string.subscription_details_granted_banner to null

        SubscriptionManagement.WEBSITE ->
            R.string.subscription_details_website_banner to R.string.subscription_details_manage_on_website

        SubscriptionManagement.GOOGLE_PLAY ->
            R.string.subscription_details_google_play_banner to R.string.subscription_details_open_google_play

        SubscriptionManagement.APP_STORE_OTHER_APP ->
            R.string.subscription_details_app_store_other_app_banner to
                R.string.subscription_details_apple_subscriptions

        SubscriptionManagement.APP_STORE_ELSEWHERE -> R.string.subscription_details_app_store_elsewhere_banner to null

        SubscriptionManagement.IN_APP, SubscriptionManagement.PORTAL -> return
    }
    NoticeCard(
        icon = Icons.Outlined.Info,
        text = stringResource(textRes),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        action = null,
    )
    if (buttonRes != null && state.hasManagePage) {
        PrimaryPageButton(
            label = stringResource(buttonRes),
            isEnabled = !state.isOffline,
            onClick = onManageClick,
        )
    }
}

private class NoticeAction(
    val label: String,
    val isEnabled: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun NoticeCard(
    icon: ImageVector,
    text: String,
    color: Color,
    contentColor: Color,
    action: NoticeAction?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = color,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                )
                action?.let { noticeAction ->
                    TextButton(
                        onClick = noticeAction.onClick,
                        enabled = noticeAction.isEnabled,
                    ) {
                        Text(text = noticeAction.label)
                    }
                }
            }
        }
    }
}

// Why: every button that leaves for a store or portal page says so with the external link icon.
@Composable
internal fun PrimaryPageButton(
    label: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            modifier = Modifier
                .padding(start = 8.dp)
                .size(18.dp),
        )
    }
}
