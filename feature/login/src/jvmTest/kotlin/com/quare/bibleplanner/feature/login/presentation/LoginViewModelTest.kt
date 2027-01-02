package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.factory.LoginUiStateFactory
import com.quare.bibleplanner.feature.login.presentation.mapper.ThrowableToLoginErrorMapper
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import com.quare.bibleplanner.feature.login.presentation.model.LoginResultMessage
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiAction
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState
import com.quare.bibleplanner.feature.login.presentation.model.SocialSignInResult
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class LoginViewModelTest {
    private var failureCause: ConnectionFailureCause? = null
    private val testDispatcher = UnconfinedTestDispatcher()
    private val credentialUnavailableException = IllegalStateException("no credential")
    private val route = LoginNavRoute(notifyResultViaSnackbar = true)
    private lateinit var viewModel: LoginViewModel
    private lateinit var authenticatedUserId: MutableStateFlow<String?>
    private lateinit var actions: List<LoginUiAction>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>
    private lateinit var testSignIns: List<TestAccount>
    private var addGoogleAccountLaunches = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the login sheet WHEN opening THEN offers every provider without loading`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = viewModel.state.value

        // Then
        assertEquals(
            LoginUiState(
                enabledProviders = listOf(LoginProvider.GOOGLE, LoginProvider.APPLE),
                loadingProvider = null,
                testAccounts = emptyList(),
                loadingTestAccount = null,
                error = null,
                showGoogleSignInUnavailableDialog = false,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN the sheet is open WHEN a session appears THEN closes the sheet itself whatever covers it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            authenticatedUserId.value = "user-1"

            // Then
            assertTrue(actions.isEmpty())
            assertEquals(listOf<NavigationCommand>(NavigationCommand.Close(route)), commands)
        }

    @Test
    fun `GIVEN no sign in left the page WHEN the session becomes authenticated THEN tracks no login`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            authenticatedUserId.value = "user-1"

            // Then
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a web sign in came back WHEN the session is authenticated THEN tracks the provider login`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                pendingRedirectProvider = LoginProvider.APPLE,
                isNewAccount = false,
            )

            // When
            authenticatedUserId.value = "user-1"

            // Then
            assertEquals(
                AnalyticsEventNames.LOGIN to mapOf<String, Any>(AnalyticsParams.METHOD to "apple"),
                trackedEvents.single(),
            )
            assertEquals(listOf<NavigationCommand>(NavigationCommand.Close(route)), commands)
        }

    @Test
    fun `GIVEN a new account back from a web sign in WHEN the session is authenticated THEN tracks a sign up`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                pendingRedirectProvider = LoginProvider.GOOGLE,
                isNewAccount = true,
            )

            // When
            authenticatedUserId.value = "user-1"

            // Then
            assertEquals(
                AnalyticsEventNames.SIGN_UP to mapOf<String, Any>(AnalyticsParams.METHOD to "google"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the sheet is open WHEN dismissing it THEN closes only the sheet and tracks the dismissal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(LoginUiEvent.DismissClick)

            // Then
            assertEquals(listOf<NavigationCommand>(NavigationCommand.Close(route)), commands)
            assertEquals(
                AnalyticsEventNames.LOGIN_SHEET_DISMISSED to
                    mapOf<String, Any>(AnalyticsParams.METHOD to "close_button"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the sheet is open WHEN choosing not now THEN closes only the sheet`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(LoginUiEvent.NotNowClick)

        // Then
        assertTrue(actions.isEmpty())
        assertEquals(listOf<NavigationCommand>(NavigationCommand.Close(route)), commands)
        assertEquals(
            AnalyticsEventNames.LOGIN_SHEET_DISMISSED to mapOf<String, Any>(AnalyticsParams.METHOD to "not_now"),
            trackedEvents.single(),
        )
    }

    @Test
    fun `GIVEN the sign in flow starts WHEN clicking a provider THEN shows it loading and tracks the start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.APPLE))

            // Then
            assertEquals(LoginProvider.APPLE, viewModel.state.value.loadingProvider)
            assertNull(viewModel.state.value.error)
            assertEquals(
                AnalyticsEventNames.LOGIN_STARTED to mapOf<String, Any>(AnalyticsParams.METHOD to "apple"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a native sign in WHEN clicking a provider THEN asks the sheet to start the provider flow`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(signInResult = Result.success(SignInStart.IN_UI))

            // When
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

            // Then
            assertEquals(LoginProvider.GOOGLE, viewModel.state.value.loadingProvider)
            assertEquals(
                listOf<LoginUiAction>(LoginUiAction.StartNativeSignIn(LoginProvider.GOOGLE)),
                actions,
            )
        }

    @Test
    fun `GIVEN a browser sign in WHEN its session comes to the open sheet THEN tracks the login once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(signInResult = Result.success(SignInStart.STARTED))
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

            // When
            authenticatedUserId.value = "user-1"

            // Then
            assertEquals(
                listOf(AnalyticsEventNames.LOGIN_STARTED, AnalyticsEventNames.LOGIN),
                trackedEvents.map { (name, _) -> name },
            )
        }

    @Test
    fun `GIVEN a browser sign in WHEN clicking a provider THEN asks the sheet for nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(signInResult = Result.success(SignInStart.STARTED))

        // When
        viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.APPLE))

        // Then
        assertEquals(LoginProvider.APPLE, viewModel.state.value.loadingProvider)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a browser sign in WHEN the person cancels it there THEN offers the providers again with no error`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(signInResult = Result.success(SignInStart.CANCELED))

            // When
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

            // Then
            assertNull(viewModel.state.value.loadingProvider)
            assertNull(viewModel.state.value.error)
            assertEquals(
                AnalyticsEventNames.LOGIN_CANCELLED to mapOf<String, Any>(AnalyticsParams.METHOD to "google"),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the sign in flow cannot start WHEN clicking a provider THEN stops loading and shows the error`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(signInResult = Result.failure(IllegalStateException("boom")))

            // When
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

            // Then
            assertNull(viewModel.state.value.loadingProvider)
            assertEquals(LoginError.GENERIC, viewModel.state.value.error)
            assertEquals(
                AnalyticsEventNames.LOGIN_FAILED to mapOf<String, Any>(
                    AnalyticsParams.METHOD to "google",
                    AnalyticsParams.REASON to "generic",
                ),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a new account WHEN the native sign in succeeds THEN tracks a sign up and notifies the success`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isNewAccount = true)

            // When
            viewModel.onEvent(
                LoginUiEvent.SocialAuthResult(
                    provider = LoginProvider.GOOGLE,
                    result = SocialSignInResult.Success,
                ),
            )

            // Then
            assertEquals(
                AnalyticsEventNames.SIGN_UP to mapOf<String, Any>(AnalyticsParams.METHOD to "google"),
                trackedEvents.single(),
            )
            assertEquals(
                listOf<LoginUiAction>(LoginUiAction.NotifyLoginResult(LoginResultMessage.SUCCESS)),
                actions,
            )
        }

    @Test
    fun `GIVEN an existing account WHEN the native sign in succeeds THEN tracks a login and keeps loading`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isNewAccount = false)
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.APPLE))

            // When
            viewModel.onEvent(
                LoginUiEvent.SocialAuthResult(
                    provider = LoginProvider.APPLE,
                    result = SocialSignInResult.Success,
                ),
            )

            // Then
            assertEquals(
                AnalyticsEventNames.LOGIN to mapOf<String, Any>(AnalyticsParams.METHOD to "apple"),
                trackedEvents.last(),
            )
            assertEquals(LoginProvider.APPLE, viewModel.state.value.loadingProvider)
        }

    @Test
    fun `GIVEN a provider loading WHEN the user closes the native sign in THEN stops loading without any message`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

            // When
            viewModel.onEvent(
                LoginUiEvent.SocialAuthResult(
                    provider = LoginProvider.GOOGLE,
                    result = SocialSignInResult.ClosedByUser,
                ),
            )

            // Then
            assertNull(viewModel.state.value.loadingProvider)
            assertNull(viewModel.state.value.error)
            assertTrue(actions.isEmpty())
            assertEquals(
                AnalyticsEventNames.LOGIN_CANCELLED to mapOf<String, Any>(AnalyticsParams.METHOD to "google"),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a request with no answer WHEN the native sign in fails THEN blames no side`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(
            LoginUiEvent.SocialAuthResult(
                provider = LoginProvider.GOOGLE,
                result = SocialSignInResult.NetworkError,
            ),
        )

        // Then
        assertEquals(LoginError.UNCONFIRMED, viewModel.state.value.error)
        assertFalse(viewModel.state.value.showGoogleSignInUnavailableDialog)
        assertEquals(listOf<LoginUiAction>(LoginUiAction.NotifyLoginResult(LoginResultMessage.ERROR)), actions)
        assertEquals(
            AnalyticsEventNames.LOGIN_FAILED to mapOf<String, Any>(
                AnalyticsParams.METHOD to "google",
                AnalyticsParams.REASON to "unconfirmed",
            ),
            trackedEvents.single(),
        )
    }

    @Test
    fun `GIVEN a missing provider email WHEN the native sign in fails THEN asks for the email`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                LoginUiEvent.SocialAuthResult(
                    provider = LoginProvider.APPLE,
                    result = SocialSignInResult.Error(
                        exception = IllegalStateException("Error getting user email from external provider"),
                    ),
                ),
            )

            // Then
            assertEquals(LoginError.EMAIL_REQUIRED, viewModel.state.value.error)
            assertEquals(
                AnalyticsEventNames.LOGIN_FAILED to mapOf<String, Any>(
                    AnalyticsParams.METHOD to "apple",
                    AnalyticsParams.REASON to "email_required",
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN no google credential on the device WHEN the native sign in fails THEN offers to add a google account`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                LoginUiEvent.SocialAuthResult(
                    provider = LoginProvider.GOOGLE,
                    result = SocialSignInResult.Error(
                        exception = credentialUnavailableException,
                    ),
                ),
            )

            // Then
            assertTrue(viewModel.state.value.showGoogleSignInUnavailableDialog)
            assertNull(viewModel.state.value.error)
            assertTrue(actions.isEmpty())
            assertEquals(
                AnalyticsEventNames.LOGIN_FAILED to mapOf<String, Any>(
                    AnalyticsParams.METHOD to "google",
                    AnalyticsParams.REASON to "google_unavailable",
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the add google account dialog WHEN confirming THEN opens the add account flow and hides the dialog`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            showGoogleSignInUnavailableDialog()

            // When
            viewModel.onEvent(LoginUiEvent.AddGoogleAccountConfirmClick)

            // Then
            assertEquals(1, addGoogleAccountLaunches)
            assertFalse(viewModel.state.value.showGoogleSignInUnavailableDialog)
            assertEquals(AnalyticsEventNames.GOOGLE_ACCOUNT_ADD_CONFIRMED to emptyMap(), trackedEvents.last())
        }

    @Test
    fun `GIVEN the add google account dialog WHEN dismissing it THEN hides it without opening the add account flow`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            showGoogleSignInUnavailableDialog()

            // When
            viewModel.onEvent(LoginUiEvent.DismissAddGoogleAccountDialog)

            // Then
            assertEquals(0, addGoogleAccountLaunches)
            assertFalse(viewModel.state.value.showGoogleSignInUnavailableDialog)
            assertEquals(AnalyticsEventNames.GOOGLE_ACCOUNT_ADD_DECLINED to emptyMap(), trackedEvents.last())
        }

    @Test
    fun `GIVEN a native UI watches the state WHEN clicking a provider THEN receives it loading`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val states = mutableListOf<LoginUiState>()
            viewModel.stateWatcher.observe { states += it }

            // When
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

            // Then
            assertEquals(listOf(null, LoginProvider.GOOGLE), states.map { it.loadingProvider })
        }

    @Test
    fun `GIVEN a native UI watches the actions WHEN the native sign in succeeds THEN receives the success`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val watchedActions = mutableListOf<LoginUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            viewModel.onEvent(
                LoginUiEvent.SocialAuthResult(
                    provider = LoginProvider.GOOGLE,
                    result = SocialSignInResult.Success,
                ),
            )

            // Then
            assertEquals(
                listOf<LoginUiAction>(LoginUiAction.NotifyLoginResult(LoginResultMessage.SUCCESS)),
                watchedActions,
            )
        }

    @Test
    fun `GIVEN a logged out user WHEN tapping the privacy policy THEN opens it over the login and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(LoginUiEvent.LegalLinkClick(LegalPage.PRIVACY_POLICY))

            // Then
            assertEquals(listOf(openLegal(LegalPage.PRIVACY_POLICY)), commands)
            assertEquals(
                LEGAL_LINK_EVENT to mapOf<String, Any>("page" to "privacy"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a logged out user WHEN tapping the terms of service THEN opens them over the login and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(LoginUiEvent.LegalLinkClick(LegalPage.TERMS_OF_SERVICE))

            // Then
            assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
            assertEquals(
                LEGAL_LINK_EVENT to mapOf<String, Any>("page" to "terms"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a sign in running WHEN tapping a legal link THEN opens and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

        // When
        viewModel.onEvent(LoginUiEvent.LegalLinkClick(LegalPage.PRIVACY_POLICY))

        // Then
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.none { it.first == LEGAL_LINK_EVENT })
    }

    @Test
    fun `GIVEN a sign in that failed WHEN tapping a legal link THEN opens it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        finishSignIn(SocialSignInResult.NetworkError)

        // When
        viewModel.onEvent(LoginUiEvent.LegalLinkClick(LegalPage.TERMS_OF_SERVICE))

        // Then
        assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
    }

    @Test
    fun `GIVEN a sign in the user cancelled WHEN tapping a legal link THEN opens it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        finishSignIn(SocialSignInResult.ClosedByUser)

        // When
        viewModel.onEvent(LoginUiEvent.LegalLinkClick(LegalPage.TERMS_OF_SERVICE))

        // Then
        assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
    }

    @Test
    fun `GIVEN a build with the test sign-in WHEN opening THEN offers the free and the Pro test accounts`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isTestSignInAvailable = true)

            // When
            val state = viewModel.state.value

            // Then
            assertEquals(listOf(TestAccount.FREE, TestAccount.PRO), state.testAccounts)
            assertNull(state.loadingTestAccount)
        }

    @Test
    fun `GIVEN the test accounts WHEN clicking one THEN signs in to that account`() = runTest(testDispatcher) {
        // Given
        prepareScenario(isTestSignInAvailable = true)

        // When
        viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.PRO))

        // Then
        assertEquals(listOf(TestAccount.PRO), testSignIns)
    }

    @Test
    fun `GIVEN a test sign in still running WHEN clicking the account THEN shows only that account loading`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isTestSignInAvailable = true,
                testSignInGate = CompletableDeferred(),
            )

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.FREE))

            // Then
            assertEquals(TestAccount.FREE, viewModel.state.value.loadingTestAccount)
            assertNull(viewModel.state.value.loadingProvider)
            assertNull(viewModel.state.value.error)
        }

    @Test
    fun `GIVEN a test sign in still running WHEN clicking another account THEN starts no second sign in`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isTestSignInAvailable = true,
                testSignInGate = CompletableDeferred(),
            )
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.FREE))

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.PRO))

            // Then
            assertEquals(listOf(TestAccount.FREE), testSignIns)
            assertEquals(TestAccount.FREE, viewModel.state.value.loadingTestAccount)
        }

    @Test
    fun `GIVEN a test sign in still running WHEN clicking a provider THEN starts no social sign in`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isTestSignInAvailable = true,
                testSignInGate = CompletableDeferred(),
            )
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.FREE))

            // When
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

            // Then
            assertNull(viewModel.state.value.loadingProvider)
        }

    @Test
    fun `GIVEN a social sign in still running WHEN clicking a test account THEN starts no test sign in`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isTestSignInAvailable = true)
            viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.PRO))

            // Then
            assertEquals(emptyList(), testSignIns)
        }

    @Test
    fun `GIVEN an error on the sheet WHEN clicking a test account THEN clears the error while it signs in`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isTestSignInAvailable = true,
                testSignInGate = CompletableDeferred(),
            )
            finishSignIn(SocialSignInResult.NetworkError)

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.PRO))

            // Then
            assertNull(viewModel.state.value.error)
            assertEquals(TestAccount.PRO, viewModel.state.value.loadingTestAccount)
        }

    @Test
    fun `GIVEN a test sign in that fails WHEN clicking the account THEN stops loading and shows a generic error`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isTestSignInAvailable = true,
                testSignInResult = Result.failure(IllegalStateException("Unauthorized")),
            )

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.PRO))

            // Then
            assertNull(viewModel.state.value.loadingTestAccount)
            assertEquals(LoginError.GENERIC, viewModel.state.value.error)
        }

    @Test
    fun `GIVEN a test sign in that times out WHEN clicking the account THEN stops loading and blames no side`() =
        runTest(testDispatcher) {
            // Given
            failureCause = ConnectionFailureCause.UNCONFIRMED
            prepareScenario(
                isTestSignInAvailable = true,
                testSignInResult = Result.failure(
                    HttpRequestTimeoutException(
                        url = "https://example.test/functions/v1/dev-sign-in",
                        timeoutMillis = 1_000,
                    ),
                ),
            )

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.FREE))

            // Then
            assertNull(viewModel.state.value.loadingTestAccount)
            assertEquals(LoginError.UNCONFIRMED, viewModel.state.value.error)
        }

    @Test
    fun `GIVEN a test sign in that succeeds WHEN clicking the account THEN leaves closing the sheet to the session`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isTestSignInAvailable = true)

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.PRO))

            // Then
            assertEquals(
                LoginUiState(
                    enabledProviders = listOf(LoginProvider.GOOGLE, LoginProvider.APPLE),
                    loadingProvider = null,
                    testAccounts = listOf(TestAccount.FREE, TestAccount.PRO),
                    loadingTestAccount = TestAccount.PRO,
                    error = null,
                    showGoogleSignInUnavailableDialog = false,
                ),
                viewModel.state.value,
            )
            assertTrue(commands.isEmpty())
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a test sign in that succeeds WHEN clicking the account THEN tracks no analytics event`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isTestSignInAvailable = true)

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.FREE))

            // Then
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a test sign in that fails WHEN clicking the account THEN tracks no analytics event`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isTestSignInAvailable = true,
                testSignInResult = Result.failure(IllegalStateException("Unauthorized")),
            )

            // When
            viewModel.onEvent(LoginUiEvent.TestAccountClick(TestAccount.FREE))

            // Then
            assertTrue(trackedEvents.isEmpty())
        }

    private fun openLegal(page: LegalPage): NavigationCommand = NavigationCommand.Navigate(
        LegalDocumentNavRoute(
            page = page,
            anchor = null,
        ),
    )

    private fun finishSignIn(result: SocialSignInResult) {
        viewModel.onEvent(LoginUiEvent.SocialLoginClick(LoginProvider.GOOGLE))
        viewModel.onEvent(
            LoginUiEvent.SocialAuthResult(
                provider = LoginProvider.GOOGLE,
                result = result,
            ),
        )
    }

    private fun showGoogleSignInUnavailableDialog() {
        viewModel.onEvent(
            LoginUiEvent.SocialAuthResult(
                provider = LoginProvider.GOOGLE,
                result = SocialSignInResult.Error(
                    exception = credentialUnavailableException,
                ),
            ),
        )
    }

    private fun TestScope.prepareScenario(
        signInResult: Result<SignInStart> = Result.success(SignInStart.STARTED),
        isNewAccount: Boolean = false,
        pendingRedirectProvider: LoginProvider? = null,
        isTestSignInAvailable: Boolean = false,
        testSignInResult: Result<Unit> = Result.success(Unit),
        testSignInGate: CompletableDeferred<Unit>? = null,
    ) {
        val navigator = Navigator()
        val recordedTestSignIns = mutableListOf<TestAccount>()
        testSignIns = recordedTestSignIns
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = recordedEvents
        addGoogleAccountLaunches = 0
        authenticatedUserId = MutableStateFlow(null)
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        viewModel = LoginViewModel(
            signInStarter = { signInResult },
            throwableToLoginErrorMapper = ThrowableToLoginErrorMapper(
                findConnectionFailureCause = { failureCause },
                diagnoseMissingAnswer = { ConnectionFailureCause.UNCONFIRMED },
            ),
            isGoogleCredentialUnavailable = { error -> error === credentialUnavailableException },
            addGoogleAccountLauncher = { addGoogleAccountLaunches++ },
            isNewAccount = { isNewAccount },
            signInToTestAccount = { account ->
                recordedTestSignIns += account
                testSignInGate?.await()
                testSignInResult
            },
            navigator = navigator,
            route = route,
            observeAuthenticatedUserId = { authenticatedUserId },
            uiStateFactory = LoginUiStateFactory(
                platform = Platform.Android,
                isTestSignInAvailable = { isTestSignInAvailable },
            ),
            pendingRedirectSignIn = FakePendingRedirectSignIn(pendingRedirectProvider),
            trackEvent = { name, params -> recordedEvents += name to params },
        )
        actions = mutableListOf<LoginUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
    }

    private companion object {
        const val LEGAL_LINK_EVENT = "login_legal_link_clicked"
    }
}

private class FakePendingRedirectSignIn(
    private var provider: LoginProvider?,
) : PendingRedirectSignIn {
    override fun save(provider: LoginProvider) {
        this.provider = provider
    }

    override fun take(): LoginProvider? = provider.also { provider = null }
}
