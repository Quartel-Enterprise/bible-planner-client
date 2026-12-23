package com.quare.bibleplanner.android.feature.connectwatch

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.android.designsystem.sheet.SheetActionButtonText
import com.quare.bibleplanner.android.designsystem.sheet.sheetActionButtonMinHeight
import com.quare.bibleplanner.android.designsystem.text.rememberSyncedTextFieldState
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchStatus
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiEvent
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiState

private val buttonShape = RoundedCornerShape(16.dp)
private val progressSize = 24.dp
private val progressStrokeWidth = 3.dp

@Composable
internal fun ConnectWatchContent(
    uiState: ConnectWatchUiState,
    onEvent: (ConnectWatchUiEvent) -> Unit,
) {
    val codeFieldState = rememberSyncedTextFieldState(
        value = uiState.code,
        onValueChange = { text -> onEvent(ConnectWatchUiEvent.OnCodeChange(text)) },
    )
    val onConnect = {
        codeFieldState.sendLatest()
        onEvent(ConnectWatchUiEvent.OnConnectClick)
    }
    AppModalBottomSheet(
        title = stringResource(R.string.connect_watch_title),
        subtitle = stringResource(R.string.connect_watch_description),
        onDismiss = { onEvent(ConnectWatchUiEvent.OnDismiss) },
    ) {
        val message = uiState.status.toMessage()
        val isError = message != null && uiState.status != ConnectWatchStatus.OFFLINE
        WatchCodeField(
            textFieldState = codeFieldState.textFieldState,
            isEnabled = !uiState.status.isBusy,
            errorMessage = message?.takeIf { isError }?.let { safeMessage -> stringResource(safeMessage) },
            onConnect = onConnect,
        )
        message?.let { safeMessage ->
            StatusMessage(
                message = safeMessage,
                isError = isError,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        ConnectButton(
            uiState = uiState,
            onClick = onConnect,
        )
    }
}

@Composable
private fun StatusMessage(
    @StringRes message: Int,
    isError: Boolean,
) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                liveRegion = if (isError) LiveRegionMode.Assertive else LiveRegionMode.Polite
            },
        text = stringResource(message),
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ConnectButton(
    uiState: ConnectWatchUiState,
    onClick: () -> Unit,
) {
    Button(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = sheetActionButtonMinHeight),
        onClick = onClick,
        enabled = uiState.isConnectEnabled,
        shape = buttonShape,
    ) {
        if (uiState.status.isBusy) {
            val description = stringResource(R.string.connect_watch_connecting)
            CircularProgressIndicator(
                modifier = Modifier
                    .size(progressSize)
                    .semantics { contentDescription = description },
                color = LocalContentColor.current,
                strokeWidth = progressStrokeWidth,
            )
        } else {
            SheetActionButtonText(text = stringResource(R.string.connect_watch_connect))
        }
    }
}

private val ConnectWatchStatus.isBusy: Boolean
    get() = this == ConnectWatchStatus.SENDING || this == ConnectWatchStatus.CONNECTED

@StringRes
private fun ConnectWatchStatus.toMessage(): Int? = when (this) {
    ConnectWatchStatus.TYPING, ConnectWatchStatus.SENDING, ConnectWatchStatus.CONNECTED -> null
    ConnectWatchStatus.INVALID_CODE -> R.string.connect_watch_invalid_code
    ConnectWatchStatus.TOO_MANY_ATTEMPTS -> R.string.connect_watch_too_many_attempts
    ConnectWatchStatus.ACCOUNT_WITHOUT_EMAIL -> R.string.connect_watch_account_without_email
    ConnectWatchStatus.FAILED -> R.string.connect_watch_failed
    ConnectWatchStatus.OFFLINE -> R.string.connect_watch_offline
}
