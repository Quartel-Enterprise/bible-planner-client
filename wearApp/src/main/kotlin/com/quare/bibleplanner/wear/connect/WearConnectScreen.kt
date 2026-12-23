package com.quare.bibleplanner.wear.connect

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PhonelinkErase
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectUiEvent
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.IconMessageItem
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.ProgressScreen

@Composable
internal fun WearConnectScreen(
    uiState: WatchConnectUiState,
    onEvent: (WatchConnectUiEvent) -> Unit,
) {
    when (uiState) {
        WatchConnectUiState.Loading, WatchConnectUiState.SignedIn -> LoadingScreen()

        WatchConnectUiState.Welcome -> MessageScreen(
            icon = Icons.Default.AccountCircle,
            titleRes = R.string.wear_connect_title,
            messageRes = R.string.wear_connect_message,
            buttonRes = R.string.wear_connect_button,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnConnectClick) },
        )

        WatchConnectUiState.SessionEnded -> MessageScreen(
            icon = Icons.AutoMirrored.Filled.Logout,
            titleRes = R.string.wear_session_ended_title,
            messageRes = R.string.wear_session_ended_message,
            buttonRes = R.string.wear_session_ended_button,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnConnectClick) },
        )

        WatchConnectUiState.Connecting -> ProgressScreen(
            title = stringResource(R.string.wear_connecting),
            message = null,
        )

        WatchConnectUiState.DownloadingPlan -> ProgressScreen(
            title = stringResource(R.string.wear_connected_title),
            message = stringResource(R.string.wear_connected_message),
        )

        is WatchConnectUiState.PhoneSignedOut -> PhoneSignedOutScreen(
            isOpenedOnPhone = uiState.isOpenedOnPhone,
            onEvent = onEvent,
        )

        WatchConnectUiState.PhoneOutOfReach -> CodeFallbackScreen(
            icon = Icons.Default.PhonelinkErase,
            titleRes = R.string.wear_phone_far_title,
            buttonRes = R.string.wear_try_again,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnRetryClick) },
            onUseCodeClick = { onEvent(WatchConnectUiEvent.OnUseCodeClick) },
        )

        WatchConnectUiState.PhoneAppMissing -> CodeFallbackScreen(
            icon = Icons.Default.InstallMobile,
            titleRes = R.string.wear_phone_app_missing_title,
            buttonRes = R.string.wear_install_on_phone,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnInstallOnPhoneClick) },
            onUseCodeClick = { onEvent(WatchConnectUiEvent.OnUseCodeClick) },
        )

        is WatchConnectUiState.Code -> WearConnectCodeScreen(uiState)

        WatchConnectUiState.CodeExpired -> MessageScreen(
            icon = Icons.Default.TimerOff,
            titleRes = R.string.wear_code_expired_title,
            messageRes = R.string.wear_code_expired_message,
            buttonRes = R.string.wear_new_code,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnUseCodeClick) },
        )

        WatchConnectUiState.AccountWithoutEmail -> RetryScreen(
            icon = Icons.Default.AccountCircle,
            titleRes = R.string.wear_no_email_title,
            messageRes = R.string.wear_no_email_message,
            onEvent = onEvent,
        )

        WatchConnectUiState.NoConnection -> RetryScreen(
            icon = Icons.Default.CloudOff,
            titleRes = R.string.wear_no_connection_title,
            messageRes = R.string.wear_connect_no_connection_message,
            onEvent = onEvent,
        )

        WatchConnectUiState.Failed -> RetryScreen(
            icon = Icons.Default.ErrorOutline,
            titleRes = R.string.wear_connect_failed_title,
            messageRes = R.string.wear_connect_failed_message,
            onEvent = onEvent,
        )
    }
}

// Why: once the phone shows its sign-in, what is left to do on the watch is to ask it again.
@Composable
private fun PhoneSignedOutScreen(
    isOpenedOnPhone: Boolean,
    onEvent: (WatchConnectUiEvent) -> Unit,
) {
    MessageScreen(
        icon = Icons.Default.AccountCircle,
        titleRes = R.string.wear_phone_signed_out_title,
        messageRes = R.string.wear_phone_signed_out_message,
        buttonRes = if (isOpenedOnPhone) R.string.wear_try_again else R.string.wear_open_on_phone,
        onButtonClick = {
            onEvent(
                if (isOpenedOnPhone) WatchConnectUiEvent.OnRetryClick else WatchConnectUiEvent.OnLogInOnPhoneClick,
            )
        },
    )
}

@Composable
private fun RetryScreen(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes messageRes: Int,
    onEvent: (WatchConnectUiEvent) -> Unit,
) {
    MessageScreen(
        icon = icon,
        titleRes = titleRes,
        messageRes = messageRes,
        buttonRes = R.string.wear_try_again,
        onButtonClick = { onEvent(WatchConnectUiEvent.OnRetryClick) },
    )
}

@Composable
private fun MessageScreen(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes messageRes: Int,
    @StringRes buttonRes: Int,
    onButtonClick: () -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(buttonRes),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = onButtonClick,
    ) {
        item {
            IconMessageItem(
                icon = icon,
                title = stringResource(titleRes),
                message = stringResource(messageRes),
            )
        }
    }
}

@Composable
private fun CodeFallbackScreen(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes buttonRes: Int,
    onButtonClick: () -> Unit,
    onUseCodeClick: () -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(buttonRes),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = onButtonClick,
    ) {
        item {
            IconMessageItem(
                icon = icon,
                title = stringResource(titleRes),
                message = null,
            )
        }
        item {
            CompactButton(
                onClick = onUseCodeClick,
                colors = ButtonDefaults.filledTonalButtonColors(),
            ) {
                Text(text = stringResource(R.string.wear_use_code))
            }
        }
    }
}
