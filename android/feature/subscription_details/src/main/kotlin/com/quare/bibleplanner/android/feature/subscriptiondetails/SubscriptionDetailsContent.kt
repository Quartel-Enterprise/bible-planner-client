package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.sheet.SheetCloseButton
import com.quare.bibleplanner.android.designsystem.sheet.SheetOrSidePanel
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState

@Composable
internal fun SubscriptionDetailsContent(
    uiState: SubscriptionDetailsUiState,
    onEvent: (SubscriptionDetailsUiEvent) -> Unit,
    onClose: () -> Unit,
) {
    val sheetCloseGuard = rememberSheetCloseGuard()
    // Why: in the panel beside the Profile tab or a landscape dialog there is no sheet to swipe away, so it gets an X.
    // Why: held outside the sheet's two forms, so a rotation between them keeps the position.
    val scrollState = rememberScrollState()
    SheetOrSidePanel(
        sheetCloseGuard = sheetCloseGuard,
        onDismiss = onClose,
    ) { hasCloseButton ->
        Column(
            modifier = Modifier
                .blockPointerInput(isBlocked = sheetCloseGuard.isClosing)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.subscription_details_title),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                )
                if (hasCloseButton) {
                    SheetCloseButton(onClick = { sheetCloseGuard.close(onClose) })
                }
            }
            when (uiState) {
                SubscriptionDetailsUiState.Loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                is SubscriptionDetailsUiState.Free -> {
                    uiState.failedPayment?.let { failedPayment ->
                        PaymentFailedSection(
                            failedPayment = failedPayment,
                            isProEnded = true,
                            isEnabled = true,
                            onUpdateClick = { onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick) },
                        )
                    }
                    FreeProCard(
                        perks = uiState.perks,
                        onSeeProClick = {
                            sheetCloseGuard.close { onEvent(SubscriptionDetailsUiEvent.OnSeeProClick) }
                        },
                    )
                }

                is SubscriptionDetailsUiState.Loaded -> LoadedSubscriptionContent(
                    state = uiState,
                    onEvent = onEvent,
                )
            }
        }
    }
    if (uiState is SubscriptionDetailsUiState.Loaded) {
        SubscriptionDetailsDialog(
            state = uiState,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun LoadedSubscriptionContent(
    state: SubscriptionDetailsUiState.Loaded,
    onEvent: (SubscriptionDetailsUiEvent) -> Unit,
) {
    SubscriptionStatusCard(state = state)
    SubscriptionNoticeSection(
        state = state,
        onEvent = onEvent,
    )
    state.planSwitch?.let { planSwitch ->
        PlanSwitchCard(
            planSwitch = planSwitch,
            renewalDate = state.expirationDate,
            isEnabled = !state.isOffline && !state.isBusy,
            isBusy = state.isBusy,
            onSwitchClick = { onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick) },
        )
    }
    ManageSubscriptionSection(
        state = state,
        onCancelClick = { onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick) },
    )
}
