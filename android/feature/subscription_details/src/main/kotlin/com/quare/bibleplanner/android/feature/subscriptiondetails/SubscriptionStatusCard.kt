package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.rememberMediumDateLabel
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement

@Composable
internal fun SubscriptionStatusCard(state: SubscriptionDetailsUiState.Loaded) {
    val rows = statusRows(state)
    // Why: the group clips its outer corners, as every segmented list in the app.
    SegmentedListColumn {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WorkspacePremium,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(getPlanTitleRes(state)),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (state.management == SubscriptionManagement.GRANTED) {
                        Text(
                            text = stringResource(R.string.subscription_details_granted_price),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                StatusChip(isCanceled = isCanceled(state))
            }
        }
        rows.forEach { row ->
            SegmentedListRow(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    text = row.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = row.value,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun StatusChip(isCanceled: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isCanceled) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primary,
        contentColor = if (isCanceled) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
    ) {
        Text(
            text = stringResource(
                if (isCanceled) R.string.subscription_details_canceled else R.string.subscription_details_active,
            ),
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 4.dp,
            ),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

internal fun isCanceled(state: SubscriptionDetailsUiState.Loaded): Boolean =
    !state.willRenew && state.management != SubscriptionManagement.GRANTED

private class StatusRow(
    val label: String,
    val value: String,
)

// Why: each line only shows when the store sent its data.
@Composable
private fun statusRows(state: SubscriptionDetailsUiState.Loaded): List<StatusRow> = buildList {
    val isGranted = state.management == SubscriptionManagement.GRANTED
    if (state.isEndless) {
        add(
            StatusRow(
                label = stringResource(R.string.subscription_details_validity),
                value = stringResource(R.string.subscription_details_no_end_date),
            ),
        )
    }
    state.expirationDate?.let { date ->
        val label = when {
            isGranted -> R.string.subscription_details_valid_until
            isCanceled(state) -> R.string.subscription_details_pro_until
            else -> R.string.subscription_details_renews
        }
        add(
            StatusRow(
                label = stringResource(label),
                value = rememberMediumDateLabel(date.date),
            ),
        )
    }
    state.pendingChange?.let { change ->
        add(
            StatusRow(
                label = stringResource(
                    R.string.subscription_details_pending_row_label,
                    rememberMediumDateLabel(change.effectiveDate.date),
                ),
                value = stringResource(change.targetPlan.toPlanNameRes()),
            ),
        )
    }
    state.purchaseDate?.let { date ->
        add(
            StatusRow(
                label = stringResource(
                    if (isGranted) R.string.subscription_details_since else R.string.subscription_details_purchase_date,
                ),
                value = rememberMediumDateLabel(date.date),
            ),
        )
    }
    state.store?.let { store ->
        add(
            StatusRow(
                label = stringResource(R.string.subscription_details_origin),
                value = stringResource(store.toLabelRes()),
            ),
        )
    }
}
