package com.quare.bibleplanner.feature.login.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccount
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.domain.usecase.IsNewAccount
import com.quare.bibleplanner.feature.login.presentation.factory.LoginUiStateFactory
import com.quare.bibleplanner.feature.login.presentation.mapper.ThrowableToLoginErrorMapper
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import com.quare.bibleplanner.feature.login.presentation.model.LoginResultMessage
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiAction
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState
import com.quare.bibleplanner.feature.login.presentation.model.SocialSignInResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel internal constructor(
    private val signInStarter: SignInStarter,
    private val throwableToLoginErrorMapper: ThrowableToLoginErrorMapper,
    private val isGoogleCredentialUnavailable: IsGoogleCredentialUnavailable,
    private val addGoogleAccountLauncher: AddGoogleAccountLauncher,
    private val isNewAccount: IsNewAccount,
    private val signInToTestAccount: SignInToTestAccount,
    private val navigator: Navigator,
    private val route: LoginNavRoute,
    observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    uiStateFactory: LoginUiStateFactory,
    pendingRedirectSignIn: PendingRedirectSignIn,
    trackEvent: TrackEvent,
) : TrackedViewModel<LoginUiEvent>(trackEvent) {
    val state: StateFlow<LoginUiState>
        field = MutableStateFlow<LoginUiState>(uiStateFactory.create())

    val uiAction: SharedFlow<LoginUiAction>
        field = MutableSharedFlow<LoginUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<LoginUiState> by lazy { FlowWatcher(state, viewModelScope) }

    val actionWatcher: FlowWatcher<LoginUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    /*
     * Why: the session is the result of a sign-in in the browser. On the web it comes back as a new page that restores
     * this sheet; on the desktop the sheet waits for it.
     */
    private var browserProvider: LoginProvider? = pendingRedirectSignIn.take()

    // Why: finding why a sign-in failed may ask the network, and by then the person may be trying another provider.
    private var signInJob: Job? = null

    init {
        observe(observeAuthenticatedUserId()) { userId ->
            if (userId != null) {
                browserProvider?.let(::trackSignInSuccess)
                browserProvider = null
                // Why: a legal text opened from the sheet may cover it, and stays open.
                navigator.close(route)
            }
        }
    }

    override fun handleEvent(uiEvent: LoginUiEvent) {
        when (uiEvent) {
            LoginUiEvent.DismissClick -> close()

            is LoginUiEvent.SocialLoginClick -> {
                if (state.value.loadingTestAccount != null) return
                state.update {
                    it.copy(
                        loadingProvider = uiEvent.provider,
                        error = null,
                    )
                }
                browserProvider = uiEvent.provider
                signInJob?.cancel()
                signInJob = viewModelScope.launch {
                    signInStarter(uiEvent.provider)
                        .onSuccess { start ->
                            when (start) {
                                SignInStart.STARTED -> Unit

                                SignInStart.IN_UI -> {
                                    browserProvider = null
                                    uiAction.emit(LoginUiAction.StartNativeSignIn(uiEvent.provider))
                                }

                                SignInStart.CANCELED -> {
                                    browserProvider = null
                                    trackLoginEvent(
                                        name = AnalyticsEventNames.LOGIN_CANCELLED,
                                        provider = uiEvent.provider,
                                    )
                                    state.update { it.copy(loadingProvider = null) }
                                }
                            }
                        }.onFailure { throwable ->
                            browserProvider = null
                            val error = throwableToLoginErrorMapper(throwable)
                            trackLoginFailed(
                                provider = uiEvent.provider,
                                reason = error.reasonParam,
                            )
                            state.update {
                                it.copy(
                                    loadingProvider = null,
                                    error = error,
                                )
                            }
                        }
                }
            }

            is LoginUiEvent.SocialAuthResult -> onSocialAuthResult(uiEvent)

            LoginUiEvent.NotNowClick -> close()

            is LoginUiEvent.LegalLinkClick -> openLegalDocument(uiEvent.page)

            LoginUiEvent.AddGoogleAccountConfirmClick -> {
                addGoogleAccountLauncher()
                state.update { it.copy(showGoogleSignInUnavailableDialog = false) }
            }

            LoginUiEvent.DismissAddGoogleAccountDialog ->
                state.update { it.copy(showGoogleSignInUnavailableDialog = false) }

            is LoginUiEvent.TestAccountClick -> startTestAccountSignIn(uiEvent.account)
        }
    }

    // Why: the session it leaves closes the sheet, as any other sign-in's does.
    private fun startTestAccountSignIn(account: TestAccount) {
        // Why: the buttons only turn off a frame after the click, and two sign-ins at once would race for the session.
        if (state.value.isSigningIn) return
        state.update {
            it.copy(
                loadingTestAccount = account,
                error = null,
            )
        }
        viewModelScope.launch {
            signInToTestAccount(account)
                .onFailure { throwable ->
                    state.update {
                        it.copy(
                            loadingTestAccount = null,
                            error = throwableToLoginErrorMapper(throwable),
                        )
                    }
                }
        }
    }

    // Why: not while a sign-in runs: the text would cover the sheet, whose own composition holds the native sign-in.
    private fun openLegalDocument(page: LegalPage) {
        if (state.value.loadingProvider != null) return
        trackEvent(
            name = AnalyticsEventNames.LOGIN_LEGAL_LINK_CLICKED,
            params = mapOf(AnalyticsParams.PAGE to page.slug),
        )
        navigator.navigate(
            LegalDocumentNavRoute(
                page = page,
                anchor = null,
            ),
        )
    }

    private fun onSocialAuthResult(uiEvent: LoginUiEvent.SocialAuthResult) {
        signInJob = viewModelScope.launch {
            val result = uiEvent.result
            val error = findLoginErrorOrNull(result)
            trackAuthResult(
                uiEvent = uiEvent,
                error = error,
            )
            if (result !is SocialSignInResult.Success) {
                state.update {
                    it.copy(
                        loadingProvider = null,
                        error = error,
                        showGoogleSignInUnavailableDialog = result.hasNoGoogleCredential(),
                    )
                }
            }
            notifyLoginResult(
                result = result,
                error = error,
            )
        }
    }

    private fun trackAuthResult(
        uiEvent: LoginUiEvent.SocialAuthResult,
        error: LoginError?,
    ) {
        when (uiEvent.result) {
            is SocialSignInResult.Success -> trackSignInSuccess(uiEvent.provider)

            is SocialSignInResult.ClosedByUser -> trackLoginEvent(
                name = AnalyticsEventNames.LOGIN_CANCELLED,
                provider = uiEvent.provider,
            )

            else -> trackLoginFailed(
                provider = uiEvent.provider,
                reason = error?.reasonParam ?: GOOGLE_UNAVAILABLE_REASON,
            )
        }
    }

    private fun trackSignInSuccess(provider: LoginProvider) {
        viewModelScope.launch {
            trackLoginEvent(
                name = if (isNewAccount()) AnalyticsEventNames.SIGN_UP else AnalyticsEventNames.LOGIN,
                provider = provider,
            )
        }
    }

    private suspend fun findLoginErrorOrNull(result: SocialSignInResult): LoginError? = when (result) {
        is SocialSignInResult.Success, is SocialSignInResult.ClosedByUser -> null

        is SocialSignInResult.NetworkError -> throwableToLoginErrorMapper.findMissingAnswerError()

        is SocialSignInResult.Error -> if (isGoogleCredentialUnavailable(result.exception)) {
            null
        } else {
            throwableToLoginErrorMapper(result.exception)
        }
    }

    private fun SocialSignInResult.hasNoGoogleCredential(): Boolean =
        this is SocialSignInResult.Error && isGoogleCredentialUnavailable(exception)

    private fun trackLoginEvent(
        name: String,
        provider: LoginProvider,
    ) {
        trackEvent(
            name = name,
            params = mapOf(AnalyticsParams.METHOD to provider.methodParam),
        )
    }

    private fun trackLoginFailed(
        provider: LoginProvider,
        reason: String,
    ) {
        trackEvent(
            name = AnalyticsEventNames.LOGIN_FAILED,
            params = mapOf(
                AnalyticsParams.METHOD to provider.methodParam,
                AnalyticsParams.REASON to reason,
            ),
        )
    }

    private val LoginProvider.methodParam: String
        get() = name.lowercase()

    private val LoginError.reasonParam: String
        get() = name.lowercase()

    private suspend fun notifyLoginResult(
        result: SocialSignInResult,
        error: LoginError?,
    ) {
        val message = when {
            result is SocialSignInResult.Success -> LoginResultMessage.SUCCESS
            error != null -> LoginResultMessage.ERROR
            else -> null
        } ?: return
        uiAction.emit(LoginUiAction.NotifyLoginResult(message))
    }

    // Why: a session that arrives as the person gives up already closed the sheet, and going back would close what is under it.
    private fun close() {
        navigator.close(route)
    }

    private companion object {
        const val GOOGLE_UNAVAILABLE_REASON = "google_unavailable"
    }
}
