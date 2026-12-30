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
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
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

        is WatchConnectUiState.Welcome -> MessageScreen(
            icon = Icons.Default.AccountCircle,
            titleRes = R.string.wear_connect_account,
            messageRes = R.string.wear_connect_message,
            buttonRes = R.string.wear_connect,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnConnectClick) },
            testAccounts = uiState.testAccounts,
            onTestAccountClick = { account -> onEvent(WatchConnectUiEvent.OnTestAccountClick(account)) },
        )

        is WatchConnectUiState.SessionEnded -> MessageScreen(
            icon = Icons.AutoMirrored.Filled.Logout,
            titleRes = R.string.wear_session_ended_title,
            messageRes = R.string.wear_session_ended_message,
            buttonRes = R.string.wear_session_ended_button,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnConnectClick) },
            testAccounts = uiState.testAccounts,
            onTestAccountClick = { account -> onEvent(WatchConnectUiEvent.OnTestAccountClick(account)) },
        )

        WatchConnectUiState.Connecting -> ProgressScreen(
            title = stringResource(R.string.wear_connecting),
            message = null,
        )

        WatchConnectUiState.GettingCode -> ProgressScreen(
            title = stringResource(R.string.wear_getting_code),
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
            messageRes = null,
            buttonRes = R.string.wear_try_again,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnRetryClick) },
            onUseCodeClick = { onEvent(WatchConnectUiEvent.OnUseCodeClick) },
        )

        is WatchConnectUiState.PhoneAppMissing -> PhoneAppMissingScreen(
            isOpenedOnPhone = uiState.isOpenedOnPhone,
            onEvent = onEvent,
        )

        is WatchConnectUiState.Code -> WearConnectCodeScreen(uiState)

        WatchConnectUiState.CodeExpired -> MessageScreen(
            icon = Icons.Default.TimerOff,
            titleRes = R.string.wear_code_expired_title,
            messageRes = R.string.wear_code_expired_message,
            buttonRes = R.string.wear_new_code,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnUseCodeClick) },
            testAccounts = emptyList(),
            onTestAccountClick = {},
        )

        // Why: the phone would refuse the same account again, and a code can be typed on a device with another one.
        WatchConnectUiState.AccountWithoutEmail -> MessageScreen(
            icon = Icons.Default.AccountCircle,
            titleRes = R.string.wear_no_email_title,
            messageRes = R.string.wear_no_email_message,
            buttonRes = R.string.wear_use_code,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnUseCodeClick) },
            testAccounts = emptyList(),
            onTestAccountClick = {},
        )

        WatchConnectUiState.NoConnection -> MessageScreen(
            icon = Icons.Default.CloudOff,
            titleRes = R.string.wear_no_connection_title,
            messageRes = R.string.wear_connect_no_connection_message,
            buttonRes = R.string.wear_try_again,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnRetryClick) },
            testAccounts = emptyList(),
            onTestAccountClick = {},
        )

        WatchConnectUiState.Failed -> CodeFallbackScreen(
            icon = Icons.Default.ErrorOutline,
            titleRes = R.string.wear_connect_failed_title,
            messageRes = R.string.wear_connect_failed_message,
            buttonRes = R.string.wear_try_again,
            onButtonClick = { onEvent(WatchConnectUiEvent.OnRetryClick) },
            onUseCodeClick = { onEvent(WatchConnectUiEvent.OnUseCodeClick) },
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
        testAccounts = emptyList(),
        onTestAccountClick = {},
    )
}

// Why: with the store open on the phone, what is left to do on the watch is to ask it again once the app is there.
@Composable
private fun PhoneAppMissingScreen(
    isOpenedOnPhone: Boolean,
    onEvent: (WatchConnectUiEvent) -> Unit,
) {
    CodeFallbackScreen(
        icon = Icons.Default.InstallMobile,
        titleRes = R.string.wear_phone_app_missing_title,
        messageRes = null,
        buttonRes = if (isOpenedOnPhone) R.string.wear_try_again else R.string.wear_install_on_phone,
        onButtonClick = {
            onEvent(
                if (isOpenedOnPhone) WatchConnectUiEvent.OnRetryClick else WatchConnectUiEvent.OnInstallOnPhoneClick,
            )
        },
        onUseCodeClick = { onEvent(WatchConnectUiEvent.OnUseCodeClick) },
    )
}

@Composable
private fun MessageScreen(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes messageRes: Int,
    @StringRes buttonRes: Int,
    onButtonClick: () -> Unit,
    testAccounts: List<TestAccount>,
    onTestAccountClick: (TestAccount) -> Unit,
) {
    val testAccountTexts = testAccounts.map { account -> account to stringResource(account.toText()) }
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
        // Why: only a debug build with the secret lists accounts here, for whoever tests the watch without a phone.
        testAccountTexts.forEach { (account, text) ->
            item {
                CompactButton(
                    onClick = { onTestAccountClick(account) },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text(text = text)
                }
            }
        }
    }
}

@StringRes
private fun TestAccount.toText(): Int = when (this) {
    TestAccount.FREE -> R.string.wear_test_account_free
    TestAccount.PRO -> R.string.wear_test_account_pro
}

@Composable
private fun CodeFallbackScreen(
    icon: ImageVector,
    @StringRes titleRes: Int,
    @StringRes messageRes: Int?,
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
                message = messageRes?.let { stringResource(it) },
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
