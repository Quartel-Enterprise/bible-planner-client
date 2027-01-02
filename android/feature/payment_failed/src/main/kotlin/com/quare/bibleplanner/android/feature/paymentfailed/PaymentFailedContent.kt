package com.quare.bibleplanner.android.feature.paymentfailed

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.date.rememberMediumDateLabel
import com.quare.bibleplanner.android.designsystem.dialog.AppAlertDialog
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.feature.paymentfailed.presentation.model.PaymentFailedUiEvent
import kotlinx.datetime.LocalDate

@Composable
internal fun PaymentFailedContent(
    route: PaymentFailedNavRoute,
    onEvent: (PaymentFailedUiEvent) -> Unit,
) {
    val endDate = route.proEndDate
    AppAlertDialog(
        title = stringResource(R.string.payment_failed_title),
        text = when {
            route.isProEnded -> stringResource(R.string.payment_failed_ended)

            endDate == null -> stringResource(R.string.payment_failed_keep)

            else -> stringResource(
                R.string.payment_failed_until,
                rememberMediumDateLabel(LocalDate.parse(endDate)),
            )
        },
        confirmText = stringResource(
            if (route.hasPaymentPage) {
                R.string.payment_failed_update_payment
            } else {
                R.string.payment_failed_see_subscription
            },
        ),
        onConfirm = { onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick) },
        dismissText = stringResource(R.string.payment_failed_not_now),
        onDismiss = { onEvent(PaymentFailedUiEvent.OnDismiss) },
        icon = Icons.Outlined.ErrorOutline,
    )
}
