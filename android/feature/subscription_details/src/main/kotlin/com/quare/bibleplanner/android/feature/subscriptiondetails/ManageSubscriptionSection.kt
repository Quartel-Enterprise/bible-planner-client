package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement

private const val DISABLED_ALPHA = 0.5f

// Why: canceling is confirmed in the sheet it opens, which says what is lost, so the row only carries the red.
@Composable
internal fun ManageSubscriptionSection(
    state: SubscriptionDetailsUiState.Loaded,
    onCancelClick: () -> Unit,
) {
    val isManagedHere = state.management == SubscriptionManagement.IN_APP ||
        state.management == SubscriptionManagement.PORTAL
    if (!isManagedHere) return
    val isEnabled = !state.isOffline && !state.isBusy
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.willRenew) {
            SegmentedListTitle(text = stringResource(R.string.subscription_details_manage_section))
            SegmentedListColumn(modifier = Modifier.alpha(if (isEnabled) 1f else DISABLED_ALPHA)) {
                SegmentedListRow(onClick = onCancelClick.takeIf { isEnabled }) {
                    Icon(
                        imageVector = Icons.Outlined.Cancel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(R.string.subscription_details_cancel_subscription),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        state.store.toBilledByRes()?.let { textRes ->
            Text(
                text = stringResource(textRes),
                modifier = Modifier.padding(horizontal = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
