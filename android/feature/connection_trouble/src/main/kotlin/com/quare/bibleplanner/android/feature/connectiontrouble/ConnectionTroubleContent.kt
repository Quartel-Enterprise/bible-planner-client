package com.quare.bibleplanner.android.feature.connectiontrouble

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.connection.ConnectionAutoRetryRow
import com.quare.bibleplanner.android.designsystem.connection.ConnectionImage
import com.quare.bibleplanner.android.designsystem.connection.ReturnFromFixEffect
import com.quare.bibleplanner.android.designsystem.connection.fixLabelResOrNull
import com.quare.bibleplanner.android.designsystem.connection.messageRes
import com.quare.bibleplanner.android.designsystem.connection.titleRes
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.toIllustration
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiState
import java.util.Date
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

private val pictureMaxWidth = 200.dp
private val buttonMaxWidth = 360.dp

@Composable
internal fun ConnectionTroubleContent(
    uiState: ConnectionTroubleUiState,
    onEvent: (ConnectionTroubleUiEvent) -> Unit,
) {
    val cause = uiState.cause
    AppModalBottomSheet(
        title = stringResource(cause?.titleRes ?: R.string.connection_trouble_resolved_title),
        onDismiss = { onEvent(ConnectionTroubleUiEvent.OnDismiss) },
    ) { sheetCloseGuard ->
        if (cause == null) {
            Text(
                text = stringResource(R.string.connection_trouble_resolved_message),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ActionButton(
                label = stringResource(R.string.connection_trouble_close),
                isEnabled = true,
                onClick = { sheetCloseGuard.close { onEvent(ConnectionTroubleUiEvent.OnDismiss) } },
            )
        } else {
            TroubleContent(
                cause = cause,
                uiState = uiState,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
private fun ColumnScope.TroubleContent(
    cause: ConnectionFailureCause,
    uiState: ConnectionTroubleUiState,
    onEvent: (ConnectionTroubleUiEvent) -> Unit,
) {
    val context = LocalContext.current
    val fixLabelRes = cause.fixLabelResOrNull
    if (fixLabelRes != null) ReturnFromFixEffect(onReturn = { onEvent(ConnectionTroubleUiEvent.OnReturnFromFix) })
    ConnectionImage(
        illustration = cause.toIllustration(),
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = pictureMaxWidth),
    )
    Text(
        text = stringResource(cause.messageRes),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FactItem(
            title = stringResource(R.string.connection_trouble_works_title),
            text = stringResource(R.string.connection_trouble_works),
        )
        FactItem(
            title = stringResource(R.string.connection_trouble_saved_title),
            text = stringResource(
                if (uiState.isSignedIn) {
                    R.string.connection_trouble_saved
                } else {
                    R.string.connection_trouble_saved_signed_out
                },
            ),
        )
        FactItem(
            title = stringResource(R.string.connection_trouble_waits_title),
            text = stringResource(R.string.connection_trouble_waits),
        )
        if (cause == ConnectionFailureCause.UNCONFIRMED) {
            FactItem(
                title = stringResource(R.string.connection_trouble_tips_title),
                text = stringResource(R.string.connection_trouble_tips),
            )
        }
    }
    ActionButton(
        label = stringResource(
            when {
                fixLabelRes != null -> fixLabelRes
                uiState.isRetrying -> DesignSystemR.string.connection_retrying
                else -> DesignSystemR.string.connection_retry
            },
        ),
        isEnabled = fixLabelRes != null || !uiState.isRetrying,
        onClick = {
            val event = if (fixLabelRes == null) {
                ConnectionTroubleUiEvent.OnRetryClick
            } else {
                ConnectionTroubleUiEvent.OnFixClick
            }
            onEvent(event)
        },
    )
    if (fixLabelRes != null) {
        ConnectionAutoRetryRow(
            cause = cause,
            onRetryClick = { onEvent(ConnectionTroubleUiEvent.OnRetryClick) },
            modifier = Modifier.align(Alignment.CenterHorizontally),
            isRetrying = uiState.isRetrying,
        )
    }
    uiState.lastAttemptAtMillis?.takeIf { fixLabelRes == null }?.let { lastAttempt ->
        Text(
            text = stringResource(
                R.string.connection_trouble_last_attempt,
                DateFormat.getTimeFormat(context).format(Date(lastAttempt)),
            ),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FactItem(
    title: String,
    text: String,
) {
    Column(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ColumnScope.ActionButton(
    label: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(top = 20.dp)
            .widthIn(max = buttonMaxWidth)
            .fillMaxWidth(),
    ) {
        Text(text = label)
    }
}
