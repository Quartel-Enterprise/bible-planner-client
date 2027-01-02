package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.core.model.legal.LegalUrl
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState
import com.quare.bibleplanner.feature.loginsyncnudge.presentation.model.LoginSyncNudgeUiEvent
import com.quare.bibleplanner.feature.loginwarning.presentation.model.LoginWarningUiEvent
import com.quare.bibleplanner.feature.logout.domain.usecase.LogoutPhase
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiAction
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiEvent
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiState
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent

internal class SignInMapper {
    fun mapLogin(state: LoginUiState): LoginState = LoginState(
        providers = state.enabledProviders,
        loadingProvider = state.loadingProvider,
        testAccounts = state.testAccounts,
        loadingTestAccount = state.loadingTestAccount,
        error = state.error?.toWindowsError(),
        privacyUrl = LegalUrl.PRIVACY_POLICY,
        termsUrl = LegalUrl.TERMS_OF_SERVICE,
    )

    fun mapLoginEvent(event: LoginEvent): LoginUiEvent = when (event) {
        is LoginEvent.SignIn -> LoginUiEvent.SocialLoginClick(event.provider)
        is LoginEvent.SignInToTestAccount -> LoginUiEvent.TestAccountClick(event.account)
        LoginEvent.Dismiss -> LoginUiEvent.NotNowClick
    }

    fun mapWarning(reason: LoginWarningReason): LoginWarningState = LoginWarningState(reason = reason.key)

    fun mapWarningEvent(event: ConfirmationEvent): LoginWarningUiEvent = when (event) {
        ConfirmationEvent.Confirm -> LoginWarningUiEvent.OnLoginClick
        ConfirmationEvent.Cancel -> LoginWarningUiEvent.OnDismiss
    }

    fun mapNudge(isDontShowAgainOn: Boolean): LoginNudgeState = LoginNudgeState(isDontShowAgainOn = isDontShowAgainOn)

    fun mapNudgeEvent(event: LoginNudgeEvent): LoginSyncNudgeUiEvent = when (event) {
        LoginNudgeEvent.Login -> LoginSyncNudgeUiEvent.OnLoginClick
        LoginNudgeEvent.Dismiss -> LoginSyncNudgeUiEvent.OnNotNow
        is LoginNudgeEvent.SetDontShowAgain -> LoginSyncNudgeUiEvent.OnDontShowAgainToggled(event.isOn)
    }

    fun mapLogout(state: LogoutUiState): LogoutState = LogoutState(
        status = when (state) {
            LogoutUiState.Idle -> LogoutStatus.Asking

            is LogoutUiState.Loading -> when (state.phase) {
                LogoutPhase.SYNCING -> LogoutStatus.Syncing
                LogoutPhase.ENDING_SESSION -> LogoutStatus.EndingSession
            }

            LogoutUiState.PendingChangesError -> LogoutStatus.Unsynced
        },
    )

    fun mapLogoutEvent(event: LogoutEvent): LogoutUiEvent = when (event) {
        LogoutEvent.Confirm -> LogoutUiEvent.ConfirmLogoutClick.OnConfirmLogout
        LogoutEvent.ConfirmUnsynced -> LogoutUiEvent.ConfirmLogoutClick.OnForceLogout
        LogoutEvent.Cancel -> LogoutUiEvent.OnCancel
    }

    fun mapLogoutAction(action: LogoutUiAction): LogoutAction = when (action) {
        is LogoutUiAction.ShowError -> LogoutAction.Failed
        LogoutUiAction.NotifySuccess -> LogoutAction.SignedOut
    }
}

// Why: the Windows app only knows these three, and a name it doesn't know would fail to read the whole state.
private fun LoginError.toWindowsError(): LoginError = when (this) {
    LoginError.CONNECTION -> LoginError.CONNECTION

    LoginError.EMAIL_REQUIRED -> LoginError.EMAIL_REQUIRED

    LoginError.GENERIC,
    LoginError.SERVER,
    LoginError.UNCONFIRMED,
    LoginError.SLOW_NETWORK,
    LoginError.CAPTIVE_PORTAL,
    LoginError.WRONG_CLOCK,
    -> LoginError.GENERIC
}
