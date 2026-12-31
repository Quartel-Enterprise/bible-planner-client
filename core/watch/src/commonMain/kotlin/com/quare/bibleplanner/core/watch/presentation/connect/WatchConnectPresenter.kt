package com.quare.bibleplanner.core.watch.presentation.connect

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccount
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.model.SettledSession
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledSession
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneApprovalResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.domain.usecase.RefreshWatchData
import com.quare.bibleplanner.core.watch.domain.usecase.RequestPhoneApproval
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkConnectionResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult
import com.quare.bibleplanner.core.watchlink.domain.usecase.AwaitWatchLinkConnection
import com.quare.bibleplanner.core.watchlink.domain.usecase.StartWatchLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

class WatchConnectPresenter internal constructor(
    private val coroutineScope: CoroutineScope,
    private val observeSettledSession: ObserveSettledSession,
    private val watchAccountRepository: WatchAccountRepository,
    private val startWatchLink: StartWatchLink,
    private val requestPhoneApproval: RequestPhoneApproval,
    private val awaitWatchLinkConnection: AwaitWatchLinkConnection,
    private val refreshWatchData: RefreshWatchData,
    private val openOnPhone: OpenOnPhone,
    private val trackEvent: TrackEvent,
    private val signInToTestAccount: SignInToTestAccount,
    isTestSignInAvailable: IsTestSignInAvailable,
) {
    val uiState: StateFlow<WatchConnectUiState>
        field = MutableStateFlow<WatchConnectUiState>(WatchConnectUiState.Loading)

    // Why: the plan the first download brings is worth a short wait, but the sync goes on by itself without the screen.
    private val firstDownloadWait: Duration = 20.seconds

    // Why: a saved session is known at once, and only an expired one waits for a connection to be renewed.
    private val sessionWait: Duration = 1.seconds

    // Why: a little over the interval between two checks of the code.
    private val lateApprovalWait: Duration = 5.seconds

    // Why: null while nobody is connecting, when the account alone says what to show.
    private val connectionState = MutableStateFlow<WatchConnectUiState?>(null)
    private var connectionJob: Job? = null
    private var lastMethod = WatchConnectMethod.PAIRED_PHONE

    // Why: empty in every build but a debug one made with the secret, so no shipped watch offers a test account.
    private val testAccounts: List<TestAccount> = if (isTestSignInAvailable()) TestAccount.entries else emptyList()

    // Why: "Try again" repeats the test sign-in that failed, and it is null once a real connection is asked for.
    private var lastTestAccount: TestAccount? = null

    /*
     * Why: the sign-in runs in the application's scope, so leaving the screen wouldn't stop it: the watch would sign in
     * behind the start screen, and a second tap there would queue another account after it. So it can't be left.
     */
    private var isSigningInToTestAccount = false

    private val logger = Logger.withTag(LOG_TAG)

    init {
        observeState()
    }

    fun onEvent(event: WatchConnectUiEvent) {
        when (event) {
            WatchConnectUiEvent.OnConnectClick -> connect(WatchConnectMethod.PAIRED_PHONE)
            WatchConnectUiEvent.OnUseCodeClick -> connect(WatchConnectMethod.CODE)
            WatchConnectUiEvent.OnRetryClick -> retry()
            WatchConnectUiEvent.OnLogInOnPhoneClick -> openLoginOnPhone()
            WatchConnectUiEvent.OnInstallOnPhoneClick -> openStoreOnPhone()
            is WatchConnectUiEvent.OnTestAccountClick -> onTestAccountClick(event.account)
            WatchConnectUiEvent.OnBack -> leave()
        }
    }

    private fun observeState() {
        coroutineScope.launch {
            combine(
                observeIsSignedIn(),
                observeIsSessionLate(),
                watchAccountRepository.observeState(),
                connectionState,
            ) { isSignedIn, isSessionLate, accountState, connectionState ->
                connectionState ?: toAccountUiState(
                    isSignedIn = isSignedIn,
                    isSessionLate = isSessionLate,
                    accountState = accountState,
                )
            }.collect { state -> uiState.value = state }
        }
    }

    // Why: null until the session is known, which never happens for an expired one while there is no connection.
    private fun observeIsSignedIn(): Flow<Boolean?> = observeSettledSession()
        .map<SettledSession, Boolean?> { session -> session is SettledSession.SignedIn }
        .onStart { emit(null) }

    private fun observeIsSessionLate(): Flow<Boolean> = flow {
        emit(false)
        delay(sessionWait)
        emit(true)
    }

    /*
     * Why: a connected watch works offline, so it opens even when its session can't be known, but only after a wait: one
     * whose session ended with the app closed would show the reading for an instant. Signed out but still saved as
     * connected lasts until the end is saved, and then until the data is erased. Signed in but not saved as connected
     * yet waits too, since the data on the watch may still be the previous account's until it is erased.
     */
    private fun toAccountUiState(
        isSignedIn: Boolean?,
        isSessionLate: Boolean,
        accountState: WatchAccountState,
    ): WatchConnectUiState = when {
        accountState == WatchAccountState.CONNECTED -> if (isSignedIn ?: isSessionLate) {
            WatchConnectUiState.SignedIn
        } else {
            WatchConnectUiState.Loading
        }

        isSignedIn != false || accountState == WatchAccountState.ENDING -> WatchConnectUiState.Loading

        accountState == WatchAccountState.ENDED -> WatchConnectUiState.SessionEnded(testAccounts)

        else -> WatchConnectUiState.Welcome(testAccounts)
    }

    private fun retry() {
        val testAccount = lastTestAccount
        if (testAccount == null) connect(lastMethod) else signInTo(testAccount)
    }

    private fun connect(method: WatchConnectMethod) {
        lastMethod = method
        lastTestAccount = null
        connectionJob?.cancel()
        connectionState.value = method.waitingState
        trackEvent(
            name = AnalyticsEventNames.WATCH_LINK_STARTED,
            params = mapOf(AnalyticsParams.METHOD to method.analyticsValue),
        )
        connectionJob = coroutineScope.launch {
            when (val result = startWatchLink()) {
                WatchLinkStartResult.NoConnection -> finish(WatchConnectUiState.NoConnection)

                WatchLinkStartResult.Failed -> finish(WatchConnectUiState.Failed)

                is WatchLinkStartResult.Started -> when (method) {
                    WatchConnectMethod.PAIRED_PHONE -> connectThroughPhone(result.link)
                    WatchConnectMethod.CODE -> connectWithCode(result.link)
                }
            }
        }
    }

    /*
     * Why: the code is watched while the phone is asked. Its answer can get lost or come late with the code approved, and
     * then the phone would say "connected" and the watch that it failed.
     */
    private suspend fun connectThroughPhone(link: WatchLinkModel) {
        coroutineScope {
            val connection = async { awaitWatchLinkConnection(link) }
            val refusal = async { findPhoneRefusal(link.code) }
            val refusedState = select {
                connection.onAwait { null }
                refusal.onAwait { state -> state }
            }
            if (refusedState == null) {
                refusal.cancel()
                handleConnection(
                    result = connection.await(),
                    expiredState = WatchConnectUiState.Failed,
                )
            } else {
                connection.cancel()
                finish(refusedState)
            }
        }
    }

    private suspend fun findPhoneRefusal(code: String): WatchConnectUiState? = when (requestPhoneApproval(code)) {
        PhoneApprovalResult.APPROVED -> null

        PhoneApprovalResult.PHONE_SIGNED_OUT -> WatchConnectUiState.PhoneSignedOut(isOpenedOnPhone = false)

        PhoneApprovalResult.PHONE_OUT_OF_REACH -> WatchConnectUiState.PhoneOutOfReach

        PhoneApprovalResult.APP_MISSING -> WatchConnectUiState.PhoneAppMissing(isOpenedOnPhone = false)

        PhoneApprovalResult.ACCOUNT_WITHOUT_EMAIL -> WatchConnectUiState.AccountWithoutEmail

        PhoneApprovalResult.FAILED -> {
            // Why: also what a phone that never answered counts as, and one more check may find its approval.
            delay(lateApprovalWait)
            WatchConnectUiState.Failed
        }
    }

    private suspend fun connectWithCode(link: WatchLinkModel) {
        val result = coroutineScope {
            val countdown = launch { showCode(link) }
            awaitWatchLinkConnection(link).also { countdown.cancel() }
        }
        handleConnection(
            result = result,
            expiredState = WatchConnectUiState.CodeExpired,
        )
    }

    // Why: the last minute counts as one, since a code that still works must not say it is valid for 0 minutes.
    private suspend fun showCode(link: WatchLinkModel) {
        var remaining = link.expiresIn
        while (remaining.isPositive()) {
            val fullMinutesAfter = (remaining - 1.nanoseconds).inWholeMinutes
            connectionState.value = WatchConnectUiState.Code(
                code = link.code.chunked(CODE_GROUP_SIZE).joinToString(separator = " "),
                validMinutes = fullMinutesAfter.toInt() + 1,
            )
            delay(remaining - fullMinutesAfter.minutes)
            remaining = fullMinutesAfter.minutes
        }
    }

    private suspend fun handleConnection(
        result: WatchLinkConnectionResult,
        expiredState: WatchConnectUiState,
    ) {
        when (result) {
            WatchLinkConnectionResult.CONNECTED -> {
                trackResult(CONNECTED_RESULT)
                downloadPlan()
            }

            WatchLinkConnectionResult.EXPIRED -> finish(expiredState)

            WatchLinkConnectionResult.FAILED -> finish(WatchConnectUiState.Failed)
        }
    }

    // Why: the sign-in is over before the account is observed, and Connect would flash between the two.
    private suspend fun downloadPlan() {
        connectionState.value = WatchConnectUiState.DownloadingPlan
        withTimeoutOrNull(firstDownloadWait) {
            watchAccountRepository.observeState().first { state -> state == WatchAccountState.CONNECTED }
            refreshWatchData()
        }
        connectionState.value = null
    }

    private fun onTestAccountClick(account: TestAccount) {
        // Why: the buttons only leave the screen a frame after the click, and a second one would sign in twice.
        if (connectionState.value == null && account in testAccounts) signInTo(account)
    }

    /*
     * Why: it ends as a connection through the phone does. KeepWatchAccount saves the session it leaves as connected,
     * as it does any other, and the plan is downloaded before the reading shows. Nothing is tracked: what a developer
     * does in a debug build says nothing about the people who use the app.
     */
    private fun signInTo(account: TestAccount) {
        lastTestAccount = account
        connectionJob?.cancel()
        connectionState.value = WatchConnectUiState.Connecting
        isSigningInToTestAccount = true
        connectionJob = coroutineScope.launch {
            val result = signInToTestAccount(account)
            isSigningInToTestAccount = false
            result
                .onSuccess {
                    // Why: the sign-in is over, so a later "Try again" or swipe back belongs to a watch link again.
                    lastTestAccount = null
                    downloadPlan()
                }.onFailure { error ->
                    logger.w(error) { "The sign-in to the ${account.name} test account failed" }
                    connectionState.value = WatchConnectUiState.Failed
                }
        }
    }

    private fun finish(state: WatchConnectUiState) {
        trackResult(state.toAnalyticsResult())
        connectionState.value = state
    }

    private fun trackResult(result: String) {
        trackEvent(
            name = AnalyticsEventNames.WATCH_LINK_FINISHED,
            params = mapOf(
                AnalyticsParams.METHOD to lastMethod.analyticsValue,
                AnalyticsParams.RESULT to result,
            ),
        )
    }

    private fun openLoginOnPhone() {
        openOnPhone(
            destination = PhoneDestination.LOGIN,
            openedState = WatchConnectUiState.PhoneSignedOut(isOpenedOnPhone = true),
        )
    }

    private fun openStoreOnPhone() {
        openOnPhone(
            destination = PhoneDestination.STORE,
            openedState = WatchConnectUiState.PhoneAppMissing(isOpenedOnPhone = true),
        )
    }

    private fun openOnPhone(
        destination: PhoneDestination,
        openedState: WatchConnectUiState,
    ) {
        connectionJob?.cancel()
        trackEvent(
            name = AnalyticsEventNames.OPEN_ON_PHONE_CLICKED,
            params = mapOf(AnalyticsParams.DESTINATION to destination.analyticsValue),
        )
        connectionJob = coroutineScope.launch {
            connectionState.value = when (openOnPhone(destination)) {
                OpenOnPhoneResult.OPENED -> openedState

                OpenOnPhoneResult.PHONE_OUT_OF_REACH -> WatchConnectUiState.PhoneOutOfReach

                // Why: the store is asked for from the screen that says the app is missing, which would look like no answer.
                OpenOnPhoneResult.APP_MISSING -> if (destination == PhoneDestination.STORE) {
                    WatchConnectUiState.Failed
                } else {
                    WatchConnectUiState.PhoneAppMissing(isOpenedOnPhone = false)
                }

                OpenOnPhoneResult.FAILED -> WatchConnectUiState.Failed
            }
        }
    }

    private fun leave() {
        if (isSigningInToTestAccount) return
        connectionJob?.cancel()
        // Why: leaving a test sign-in dismisses no watch link, and none of it is tracked.
        val isLeavingWatchLink = lastTestAccount == null
        lastTestAccount = null
        connectionState.value = null
        if (isLeavingWatchLink) {
            trackEvent(
                name = AnalyticsEventNames.WATCH_LINK_DISMISSED,
                params = emptyMap(),
            )
        }
    }

    private fun WatchConnectUiState.toAnalyticsResult(): String = when (this) {
        is WatchConnectUiState.PhoneSignedOut -> "phone_signed_out"
        WatchConnectUiState.PhoneOutOfReach -> "phone_out_of_reach"
        is WatchConnectUiState.PhoneAppMissing -> "phone_app_missing"
        WatchConnectUiState.CodeExpired -> "code_expired"
        WatchConnectUiState.AccountWithoutEmail -> "account_without_email"
        WatchConnectUiState.NoConnection -> "no_connection"
        else -> "failed"
    }

    private companion object {
        const val CODE_GROUP_SIZE = 3
        const val CONNECTED_RESULT = "connected"
        const val LOG_TAG = "WatchConnect"
    }
}
