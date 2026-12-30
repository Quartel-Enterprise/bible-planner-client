package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState
import com.quare.bibleplanner.feature.loginsyncnudge.presentation.model.LoginSyncNudgeUiEvent
import com.quare.bibleplanner.feature.loginwarning.presentation.model.LoginWarningUiEvent
import com.quare.bibleplanner.feature.logout.domain.usecase.LogoutPhase
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutError
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiAction
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiEvent
import com.quare.bibleplanner.feature.logout.presentation.model.LogoutUiState
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SignInMapperTest {
    private val mapper = SignInMapper()

    @Test
    fun `GIVEN a login nobody started WHEN mapping it THEN has the providers in the shared order`() {
        // Given
        val state = loginState(enabledProviders = listOf(LoginProvider.APPLE, LoginProvider.GOOGLE))

        // When
        val mapped = mapper.mapLogin(state)

        // Then
        assertEquals(
            LoginState(
                providers = listOf(LoginProvider.APPLE, LoginProvider.GOOGLE),
                loadingProvider = null,
                testAccounts = emptyList(),
                loadingTestAccount = null,
                isSigningIn = false,
                error = null,
                privacyUrl = "https://www.bibleplanner.app/privacy",
                termsUrl = "https://www.bibleplanner.app/terms",
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a provider signing in WHEN mapping the login THEN it is the one loading`() {
        // Given
        val state = loginState(loadingProvider = LoginProvider.APPLE)

        // When
        val loadingProvider = mapper.mapLogin(state).loadingProvider

        // Then
        assertEquals(LoginProvider.APPLE, loadingProvider)
    }

    @Test
    fun `GIVEN every login error WHEN mapping the login THEN has that error`() {
        // Given
        val states = LoginError.entries.map { error -> loginState(error = error) }

        // When
        val errors = states.map { state -> mapper.mapLogin(state).error }

        // Then
        assertEquals(listOf<LoginError?>(LoginError.CONNECTION, LoginError.EMAIL_REQUIRED, LoginError.GENERIC), errors)
    }

    @Test
    fun `GIVEN every login event WHEN mapping them THEN signs in with the provider and dismissing is not now`() {
        // Given
        val events = listOf(
            LoginEvent.SignIn(LoginProvider.GOOGLE),
            LoginEvent.SignIn(LoginProvider.APPLE),
            LoginEvent.Dismiss,
        )

        // When
        val mapped = events.map(mapper::mapLoginEvent)

        // Then
        assertEquals(
            listOf<LoginUiEvent>(
                LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE),
                LoginUiEvent.SocialLoginClick(LoginProvider.APPLE),
                LoginUiEvent.NotNowClick,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN test accounts and no sign-in running WHEN mapping the login THEN offers them in the shared order`() {
        // Given
        val state = loginState(testAccounts = listOf(TestAccount.PRO, TestAccount.FREE))

        // When
        val mapped = mapper.mapLogin(state)

        // Then
        assertEquals(
            LoginState(
                providers = listOf(LoginProvider.GOOGLE, LoginProvider.APPLE),
                loadingProvider = null,
                testAccounts = listOf(TestAccount.PRO, TestAccount.FREE),
                loadingTestAccount = null,
                isSigningIn = false,
                error = null,
                privacyUrl = "https://www.bibleplanner.app/privacy",
                termsUrl = "https://www.bibleplanner.app/terms",
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN each test account signing in WHEN mapping the login THEN it is the one loading and no provider is`() {
        // Given
        val states = TestAccount.entries.map { account ->
            loginState(
                testAccounts = TestAccount.entries,
                loadingTestAccount = account,
            )
        }

        // When
        val mapped = states.map(mapper::mapLogin)

        // Then
        assertEquals(
            listOf(
                Triple(
                    first = null,
                    second = TestAccount.FREE,
                    third = true,
                ),
                Triple(
                    first = null,
                    second = TestAccount.PRO,
                    third = true,
                ),
            ),
            mapped.map(::signingIn),
        )
    }

    @Test
    fun `GIVEN a test account signing in WHEN mapping the login THEN still offers every account`() {
        // Given
        val state = loginState(
            testAccounts = TestAccount.entries,
            loadingTestAccount = TestAccount.PRO,
        )

        // When
        val testAccounts = mapper.mapLogin(state).testAccounts

        // Then
        assertEquals(listOf(TestAccount.FREE, TestAccount.PRO), testAccounts)
    }

    @Test
    fun `GIVEN a provider signing in WHEN mapping the login THEN a sign-in runs and no test account is loading`() {
        // Given
        val state = loginState(
            loadingProvider = LoginProvider.GOOGLE,
            testAccounts = TestAccount.entries,
        )

        // When
        val mapped = mapper.mapLogin(state)

        // Then
        assertEquals(
            Triple(
                first = LoginProvider.GOOGLE,
                second = null,
                third = true,
            ),
            signingIn(mapped),
        )
    }

    @Test
    fun `GIVEN a build without test accounts WHEN mapping the login THEN offers none and no sign-in runs`() {
        // Given
        val state = loginState(testAccounts = emptyList())

        // When
        val mapped = mapper.mapLogin(state)

        // Then
        assertEquals(
            listOf(emptyList<TestAccount>(), null, false),
            listOf(mapped.testAccounts, mapped.loadingTestAccount, mapped.isSigningIn),
        )
    }

    @Test
    fun `GIVEN a click on each test account WHEN mapping the events THEN signs in to that account`() {
        // Given
        val events = listOf(
            LoginEvent.SignInToTestAccount(TestAccount.FREE),
            LoginEvent.SignInToTestAccount(TestAccount.PRO),
        )

        // When
        val mapped = events.map(mapper::mapLoginEvent)

        // Then
        assertEquals(
            listOf<LoginUiEvent>(
                LoginUiEvent.TestAccountClick(TestAccount.FREE),
                LoginUiEvent.TestAccountClick(TestAccount.PRO),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN reasons to log in WHEN mapping the warning THEN has the key of each`() {
        // Given
        val reasons = listOf(
            LoginWarningReason.Preferences.Theme,
            LoginWarningReason.Preferences.Language,
            LoginWarningReason.DayStudy,
        )

        // When
        val keys = reasons.map { reason -> mapper.mapWarning(reason).reason }

        // Then
        assertEquals(listOf("preferences_theme", "preferences_language", "day_study"), keys)
    }

    @Test
    fun `GIVEN the answers to the warning WHEN mapping them THEN confirming logs in and cancelling dismisses`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val mapped = events.map(mapper::mapWarningEvent)

        // Then
        assertEquals(
            listOf<LoginWarningUiEvent>(LoginWarningUiEvent.OnLoginClick, LoginWarningUiEvent.OnDismiss),
            mapped,
        )
    }

    @Test
    fun `GIVEN do not show again on and off WHEN mapping the nudge THEN has each value`() {
        // Given
        val values = listOf(true, false)

        // When
        val mapped = values.map(mapper::mapNudge)

        // Then
        assertEquals(
            listOf(
                LoginNudgeState(isDontShowAgainOn = true),
                LoginNudgeState(isDontShowAgainOn = false),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN every nudge event WHEN mapping them THEN dismissing is not now and the box keeps its value`() {
        // Given
        val events = listOf(
            LoginNudgeEvent.Login,
            LoginNudgeEvent.Dismiss,
            LoginNudgeEvent.SetDontShowAgain(isOn = true),
            LoginNudgeEvent.SetDontShowAgain(isOn = false),
        )

        // When
        val mapped = events.map(mapper::mapNudgeEvent)

        // Then
        assertEquals(
            listOf<LoginSyncNudgeUiEvent>(
                LoginSyncNudgeUiEvent.OnLoginClick,
                LoginSyncNudgeUiEvent.OnNotNow,
                LoginSyncNudgeUiEvent.OnDontShowAgainToggled(isChecked = true),
                LoginSyncNudgeUiEvent.OnDontShowAgainToggled(isChecked = false),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN every step of the logout WHEN mapping it THEN each has its status`() {
        // Given
        val states = listOf(
            LogoutUiState.Idle,
            LogoutUiState.Loading(LogoutPhase.SYNCING),
            LogoutUiState.Loading(LogoutPhase.ENDING_SESSION),
            LogoutUiState.PendingChangesError,
        )

        // When
        val statuses = states.map { state -> mapper.mapLogout(state).status }

        // Then
        assertEquals(
            listOf(
                LogoutStatus.Asking,
                LogoutStatus.Syncing,
                LogoutStatus.EndingSession,
                LogoutStatus.Unsynced,
            ),
            statuses,
        )
    }

    @Test
    fun `GIVEN every logout event WHEN mapping them THEN only the unsynced one skips sending the changes`() {
        // Given
        val events = listOf(LogoutEvent.Confirm, LogoutEvent.ConfirmUnsynced, LogoutEvent.Cancel)

        // When
        val mapped = events.map(mapper::mapLogoutEvent)

        // Then
        assertEquals(
            listOf(
                LogoutUiEvent.ConfirmLogoutClick.OnConfirmLogout,
                LogoutUiEvent.ConfirmLogoutClick.OnForceLogout,
                LogoutUiEvent.OnCancel,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a logout that failed and one that worked WHEN mapping the actions THEN each has its own`() {
        // Given
        val actions = listOf(LogoutUiAction.ShowError(LogoutError.UNKNOWN), LogoutUiAction.NotifySuccess)

        // When
        val mapped = actions.map(mapper::mapLogoutAction)

        // Then
        assertEquals(listOf(LogoutAction.Failed, LogoutAction.SignedOut), mapped)
    }

    // The provider loading, the test account loading and whether a sign-in runs.
    private fun signingIn(state: LoginState): Triple<LoginProvider?, TestAccount?, Boolean> = Triple(
        first = state.loadingProvider,
        second = state.loadingTestAccount,
        third = state.isSigningIn,
    )

    private fun loginState(
        enabledProviders: List<LoginProvider> = listOf(LoginProvider.GOOGLE, LoginProvider.APPLE),
        loadingProvider: LoginProvider? = null,
        testAccounts: List<TestAccount> = emptyList(),
        loadingTestAccount: TestAccount? = null,
        error: LoginError? = null,
    ): LoginUiState = LoginUiState(
        enabledProviders = enabledProviders,
        loadingProvider = loadingProvider,
        testAccounts = testAccounts,
        loadingTestAccount = loadingTestAccount,
        error = error,
        showGoogleSignInUnavailableDialog = false,
    )
}
