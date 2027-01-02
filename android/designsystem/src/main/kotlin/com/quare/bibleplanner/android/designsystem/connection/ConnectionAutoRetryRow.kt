package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

@Composable
fun ConnectionAutoRetryRow(
    cause: ConnectionFailureCause,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                if (cause == ConnectionFailureCause.WRONG_CLOCK) {
                    R.string.connection_auto_retry_on_return
                } else {
                    R.string.connection_auto_retry
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onRetryClick) {
            Text(
                text = stringResource(R.string.connection_retry_now),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
