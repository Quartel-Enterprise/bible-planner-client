package com.quare.bibleplanner.feature.paywall.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.model.legal.LegalUrl
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.CongratsNavRoute
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.plan.domain.usecase.GetMaxFreeNotesAmountUseCase
import com.quare.bibleplanner.core.provider.ads.domain.model.RewardedAdAvailability
import com.quare.bibleplanner.core.provider.ads.domain.model.RewardedAdResult
import com.quare.bibleplanner.core.provider.ads.testing.FakeRewardedAdService
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.CheckoutKind
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.GetIntRemoteConfig
import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.factory.PaywallUiStateFactory
import com.quare.bibleplanner.feature.paywall.presentation.mapper.PaywallAnalyticsReasonMapper
import com.quare.bibleplanner.feature.paywall.presentation.mapper.PaywallExceptionMapper
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallBillingOperation
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallError
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiAction
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiEvent
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class PaywallViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val route = PaywallNavRoute(PaywallEntrySource.NOTES_LIMIT)
    private lateinit var viewModel: PaywallViewModel
    private lateinit var actions: List<PaywallUiAction>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>
    private lateinit var reopenedCheckouts: List<StorePackage>
    private lateinit var purchasedPackages: List<StorePackage>
    private lateinit var isProUser: MutableStateFlow<Boolean>
    private var paywallImpressions = 0
    private var offeringsRequests = 0
    private val halfRepeatGuard = 500.milliseconds
    private val pastRepeatGuard = 1100.milliseconds

    private val monthlyPackage = StorePackage(
        identifier = "monthly",
        priceString = "$10.00",
        priceMicros = 10_000_000,
        title = "Monthly",
        description = "Monthly plan",
        type = StorePackageType.MONTHLY,
        originalObject = null,
    )

    private val annualPackage = StorePackage(
        identifier = "annual",
        priceString = "$60.00",
        priceMicros = 60_000_000,
        title = "Annual",
        description = "Annual plan",
        type = StorePackageType.ANNUAL,
        originalObject = null,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN available offerings WHEN opening THEN tracks the view and shows the plans`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = viewModel.uiState.value

        // Then
        val success = assertIs<PaywallUiState.Success>(state)
        assertEquals("Google Play Store", success.storeName)
        assertEquals(
            AnalyticsEventNames.PAYWALL_VIEWED to mapOf<String, Any>(AnalyticsParams.SOURCE to "notes_limit"),
            trackedEvents.single(),
        )
        assertEquals(1, paywallImpressions)
    }

    @Test
    fun `GIVEN the desktop app WHEN opening THEN names Stripe as the store`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Desktop.Linux)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals("Stripe", assertIs<PaywallUiState.Success>(state).storeName)
    }

    @Test
    fun `GIVEN the Mac app WHEN opening THEN names the App Store as the store`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Desktop.MacOs)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals("App Store", assertIs<PaywallUiState.Success>(state).storeName)
    }

    @Test
    fun `GIVEN the Mac app WHEN a restore succeeds THEN tracks the App Store`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Desktop.MacOs)

        // When
        viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

        // Then
        assertEquals(
            AnalyticsEventNames.RESTORE_COMPLETED to mapOf<String, Any>(AnalyticsParams.STORE to "app_store"),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN the jvm target on a Mac WHEN a restore succeeds THEN names Stripe and tracks desktop`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                platform = Platform.Desktop.MacOs,
                checkoutKind = CheckoutKind.BROWSER_TAB,
            )

            // When
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // Then
            val storeName = assertIs<PaywallUiState.Success>(viewModel.uiState.value).storeName
            assertEquals(
                expected = "Stripe" to mapOf<String, Any>(AnalyticsParams.STORE to "desktop"),
                actual = storeName to trackedEvents.last().second,
            )
        }

    @Test
    fun `GIVEN the web app WHEN opening THEN names Stripe as the store`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Web)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals("Stripe", assertIs<PaywallUiState.Success>(state).storeName)
    }

    @Test
    fun `GIVEN the web app WHEN a restore succeeds THEN tracks the web store`() = runTest(testDispatcher) {
        // Given
        prepareScenario(platform = Platform.Web)

        // When
        viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

        // Then
        assertEquals(
            AnalyticsEventNames.RESTORE_COMPLETED to mapOf<String, Any>(AnalyticsParams.STORE to "web"),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN failing offerings WHEN opening THEN shows the error state`() = runTest(testDispatcher) {
        // Given
        prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(PaywallUiState.Error, state)
    }

    @Test
    fun `GIVEN the annual plan selected WHEN going back THEN tracks the dismissal with the plan and navigates back`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(PaywallUiEvent.OnBackClick)

            // Then
            assertEquals(
                AnalyticsEventNames.PAYWALL_DISMISSED to
                    mapOf<String, Any>(AnalyticsParams.SUBSCRIPTION_PLAN to "annual"),
                trackedEvents.last(),
            )
            assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        }

    @Test
    fun `GIVEN the paywall failed to load WHEN going back THEN tracks the dismissal without a plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })

            // When
            viewModel.onEvent(PaywallUiEvent.OnBackClick)

            // Then
            assertEquals(AnalyticsEventNames.PAYWALL_DISMISSED to emptyMap(), trackedEvents.last())
        }

    @Test
    fun `GIVEN the annual plan selected WHEN selecting the monthly plan THEN tracks it and moves the selection`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))

            // Then
            val state = assertIs<PaywallUiState.Success>(viewModel.uiState.value)
            assertEquals(
                listOf(SubscriptionPlanType.Monthly),
                state.subscriptionPlans.filter { it.isSelected }.map { it.type },
            )
            assertEquals(
                AnalyticsEventNames.PAYWALL_PLAN_SELECTED to
                    mapOf<String, Any>(AnalyticsParams.SUBSCRIPTION_PLAN to "monthly"),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the annual plan selected WHEN selecting it again THEN does not track a new selection`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Annual))

            // Then
            assertEquals(listOf(AnalyticsEventNames.PAYWALL_VIEWED), trackedEvents.map { it.first })
        }

    @Test
    fun `GIVEN the paywall failed to load WHEN selecting a plan THEN keeps the error state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })

            // When
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))

            // Then
            assertEquals(PaywallUiState.Error, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN a logged out user WHEN starting the pro journey THEN asks to log in before purchasing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.Purchase.key)),
                ),
                commands,
            )
            assertTrue(purchasedPackages.isEmpty())
        }

    @Test
    fun `GIVEN a successful purchase WHEN starting the pro journey THEN buys the selected plan and opens congrats`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(listOf(annualPackage), purchasedPackages)
            val purchaseParams = mapOf<String, Any>(
                AnalyticsParams.SUBSCRIPTION_PLAN to "annual",
                AnalyticsParams.PACKAGE_ID to "annual",
                AnalyticsParams.PRICE to "$60.00",
                AnalyticsParams.STORE to "play_store",
            )
            assertEquals(
                listOf(
                    AnalyticsEventNames.PURCHASE_STARTED to purchaseParams,
                    AnalyticsEventNames.PURCHASE_COMPLETED to purchaseParams,
                ),
                trackedEvents.drop(1),
            )
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.NavigateReplacingTop(CongratsNavRoute)),
                commands,
            )
            assertFalse(assertIs<PaywallUiState.Success>(viewModel.uiState.value).isPurchasing)
        }

    @Test
    fun `GIVEN the monthly plan selected WHEN starting the pro journey THEN buys the monthly package`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(listOf(monthlyPackage), purchasedPackages)
        }

    @Test
    fun `GIVEN a cancelled purchase WHEN starting the pro journey THEN tracks the failure and shows a snackbar`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                platform = Platform.Ios,
                purchaseResult = { Result.failure(BillingException.UserCancelled()) },
            )

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(
                AnalyticsEventNames.PURCHASE_FAILED to mapOf<String, Any>(
                    AnalyticsParams.REASON to "user_cancelled",
                    AnalyticsParams.SUBSCRIPTION_PLAN to "annual",
                    AnalyticsParams.STORE to "app_store",
                ),
                trackedEvents.last(),
            )
            assertEquals(
                listOf(PaywallUiAction.ShowError(PaywallError.PURCHASE_CANCELLED, storeName = "App Store")),
                actions,
            )
            assertFalse(assertIs<PaywallUiState.Success>(viewModel.uiState.value).isPurchasing)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a purchase in progress WHEN starting the pro journey again THEN does not buy twice`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(purchaseResult = { pendingPurchase.await() })
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(listOf(annualPackage), purchasedPackages)
            assertTrue(assertIs<PaywallUiState.Success>(viewModel.uiState.value).isPurchasing)
        }

    @Test
    fun `GIVEN the login check still running WHEN starting the pro journey twice THEN buys once`() =
        runTest(testDispatcher) {
            // Given
            val pendingLoginCheck = CompletableDeferred<String?>()
            prepareScenario(authenticatedUserId = { pendingLoginCheck.await() })
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            pendingLoginCheck.complete("user-1")

            // Then
            assertEquals(listOf(annualPackage), purchasedPackages)
        }

    @Test
    fun `GIVEN a restore checking the login WHEN starting the pro journey THEN ignores it until the restore ends`() =
        runTest(testDispatcher) {
            // Given
            val pendingLoginCheck = CompletableDeferred<String?>()
            var loginCheck: suspend () -> String? = { pendingLoginCheck.await() }
            prepareScenario(authenticatedUserId = { loginCheck() })
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            loginCheck = { "user-1" }
            pendingLoginCheck.complete("user-1")
            assertTrue(purchasedPackages.isEmpty())

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(listOf(annualPackage), purchasedPackages)
        }

    @Test
    fun `GIVEN no package matching the selected plan WHEN starting the pro journey THEN does not purchase`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.success(listOf(annualPackage)) })
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertTrue(purchasedPackages.isEmpty())
        }

    @Test
    fun `GIVEN the paywall failed to load WHEN starting the pro journey THEN does not purchase`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertTrue(purchasedPackages.isEmpty())
        }

    @Test
    fun `GIVEN a logged out user WHEN restoring purchases THEN asks to log in`() = runTest(testDispatcher) {
        // Given
        prepareScenario(userId = null)

        // When
        viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

        // Then
        assertEquals(
            listOf<NavigationCommand>(
                NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.Purchase.key)),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN a successful restore WHEN restoring purchases THEN tracks it and opens congrats`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Desktop.Windows)

            // When
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // Then
            assertEquals(
                AnalyticsEventNames.RESTORE_COMPLETED to mapOf<String, Any>(AnalyticsParams.STORE to "desktop"),
                trackedEvents.last(),
            )
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.NavigateReplacingTop(CongratsNavRoute)),
                commands,
            )
            assertFalse(assertIs<PaywallUiState.Success>(viewModel.uiState.value).isPurchasing)
        }

    @Test
    fun `GIVEN a failed restore WHEN restoring purchases THEN shows a snackbar naming the store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(restoreResult = { Result.failure(BillingException.RestorePurchaseFailed()) })

            // When
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // Then
            assertEquals(
                AnalyticsEventNames.RESTORE_FAILED to mapOf<String, Any>(
                    AnalyticsParams.REASON to "restore_failed",
                    AnalyticsParams.STORE to "play_store",
                ),
                trackedEvents.last(),
            )
            assertEquals(
                listOf(
                    PaywallUiAction.ShowError(
                        error = PaywallError.RESTORE_PURCHASE_FAILED,
                        storeName = "Google Play Store",
                    ),
                ),
                actions,
            )
            assertFalse(assertIs<PaywallUiState.Success>(viewModel.uiState.value).isPurchasing)
        }

    @Test
    fun `GIVEN the paywall failed to load WHEN a restore succeeds THEN still opens congrats`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })

            // When
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // Then
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.NavigateReplacingTop(CongratsNavRoute)),
                commands,
            )
            assertEquals(PaywallUiState.Error, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the paywall failed to load WHEN a restore fails THEN keeps the error state and shows a snackbar`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                getOfferings = { Result.failure(IllegalStateException("boom")) },
                restoreResult = { Result.failure(BillingException.RestorePurchaseFailed()) },
            )

            // When
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // Then
            assertEquals(PaywallUiState.Error, viewModel.uiState.value)
            assertEquals(1, actions.size)
        }

    @Test
    fun `GIVEN no purchase started WHEN the user becomes pro elsewhere THEN closes the paywall`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            isProUser.value = true

            // Then
            assertEquals(listOf<NavigationCommand>(NavigationCommand.Close(route)), commands)
        }

    @Test
    fun `GIVEN a purchase that failed WHEN the user becomes pro elsewhere THEN closes the paywall`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(purchaseResult = { Result.failure(BillingException.UserCancelled()) })
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            isProUser.value = true

            // Then
            assertEquals(listOf<NavigationCommand>(NavigationCommand.Close(route)), commands)
        }

    @Test
    fun `GIVEN a restore that failed WHEN the user becomes pro elsewhere THEN closes the paywall`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(restoreResult = { Result.failure(BillingException.RestorePurchaseFailed()) })
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // When
            isProUser.value = true

            // Then
            assertEquals(listOf<NavigationCommand>(NavigationCommand.Close(route)), commands)
        }

    @Test
    fun `GIVEN a purchase started WHEN the user becomes pro THEN leaves the navigation to the purchase flow`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(purchaseResult = { pendingPurchase.await() })
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            isProUser.value = true

            // Then
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN available offerings WHEN a native UI watches the state THEN receives the current state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val states = mutableListOf<PaywallUiState>()

            // When
            viewModel.stateWatcher.observe { states += it }

            // Then
            assertEquals(listOf(viewModel.uiState.value), states)
            assertIs<PaywallUiState.Success>(states.single())
        }

    @Test
    fun `GIVEN failing offerings WHEN a native UI watches the state THEN receives the error state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })
            val states = mutableListOf<PaywallUiState>()

            // When
            viewModel.stateWatcher.observe { states += it }

            // Then
            assertEquals(listOf<PaywallUiState>(PaywallUiState.Error), states)
        }

    @Test
    fun `GIVEN a native UI watches the state WHEN selecting the monthly plan THEN receives the updated selection`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val states = mutableListOf<PaywallUiState>()
            viewModel.stateWatcher.observe { states += it }

            // When
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))

            // Then
            assertEquals(2, states.size)
            assertEquals(
                listOf(SubscriptionPlanType.Monthly),
                assertIs<PaywallUiState.Success>(states.last())
                    .subscriptionPlans
                    .filter { it.isSelected }
                    .map { it.type },
            )
        }

    @Test
    fun `GIVEN a native UI watches the actions WHEN a purchase is cancelled THEN receives the error with the store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                platform = Platform.Ios,
                purchaseResult = { Result.failure(BillingException.UserCancelled()) },
            )
            val watchedActions = mutableListOf<PaywallUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(
                listOf<PaywallUiAction>(
                    PaywallUiAction.ShowError(PaywallError.PURCHASE_CANCELLED, storeName = "App Store"),
                ),
                watchedActions,
            )
        }

    @Test
    fun `GIVEN a native UI watches the actions WHEN a restore fails THEN receives the error with the store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(restoreResult = { Result.failure(BillingException.RestorePurchaseFailed()) })
            val watchedActions = mutableListOf<PaywallUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // Then
            assertEquals(
                listOf<PaywallUiAction>(
                    PaywallUiAction.ShowError(
                        error = PaywallError.RESTORE_PURCHASE_FAILED,
                        storeName = "Google Play Store",
                    ),
                ),
                watchedActions,
            )
        }

    @Test
    fun `GIVEN a native UI watches the actions WHEN a purchase succeeds THEN receives no action`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val watchedActions = mutableListOf<PaywallUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(emptyList(), watchedActions)
        }

    @Test
    fun `GIVEN the plans failed to load WHEN retrying and the store answers THEN shows the plans`() =
        runTest(testDispatcher) {
            // Given
            var storeAnswer: Result<List<StorePackage>> = Result.failure(IllegalStateException("boom"))
            prepareScenario(getOfferings = { storeAnswer })
            storeAnswer = Result.success(listOf(monthlyPackage, annualPackage))

            // When
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)

            // Then
            val state = assertIs<PaywallUiState.Success>(viewModel.uiState.value)
            assertEquals(
                listOf(SubscriptionPlanType.Monthly, SubscriptionPlanType.Annual),
                state.subscriptionPlans.map { it.type },
            )
            assertEquals(2, offeringsRequests)
        }

    @Test
    fun `GIVEN the plans failed to load WHEN retrying and the store has not answered yet THEN shows loading`() =
        runTest(testDispatcher) {
            // Given
            val pendingAnswer = CompletableDeferred<Result<List<StorePackage>>>()
            var storeAnswer: suspend () -> Result<List<StorePackage>> = {
                Result.failure(IllegalStateException("boom"))
            }
            prepareScenario(getOfferings = { storeAnswer() })
            storeAnswer = { pendingAnswer.await() }

            // When
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)

            // Then
            assertEquals(PaywallUiState.Loading, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the store keeps failing WHEN retrying THEN asks the store again and shows the error state again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })
            val states = mutableListOf<PaywallUiState>()
            backgroundScope.launch { viewModel.uiState.collect { states += it } }

            // When
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)

            // Then
            assertEquals(
                listOf(PaywallUiState.Error, PaywallUiState.Loading, PaywallUiState.Error),
                states,
            )
            assertEquals(2, offeringsRequests)
        }

    @Test
    fun `GIVEN the plans failed to load WHEN retrying THEN tracks the retry without params`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })

            // When
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)

            // Then
            assertEquals("paywall_retry_clicked" to emptyMap(), trackedEvents.last())
        }

    @Test
    fun `GIVEN the plans already shown WHEN retrying THEN does not track a retry`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(PaywallUiEvent.OnRetryClick)

        // Then
        assertEquals(emptyList(), trackedEvents.filter { it.first == "paywall_retry_clicked" })
    }

    @Test
    fun `GIVEN the plans shown with the monthly one selected WHEN retrying THEN does not reload them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))
            val stateBeforeRetry = viewModel.uiState.value

            // When
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)

            // Then
            assertEquals(1, offeringsRequests)
            assertEquals(stateBeforeRetry, viewModel.uiState.value)
            assertEquals(
                listOf(SubscriptionPlanType.Monthly),
                assertIs<PaywallUiState.Success>(viewModel.uiState.value)
                    .subscriptionPlans
                    .filter { it.isSelected }
                    .map { it.type },
            )
        }

    @Test
    fun `GIVEN the plans still loading WHEN retrying THEN does not ask the store a second time`() =
        runTest(testDispatcher) {
            // Given
            val pendingAnswer = CompletableDeferred<Result<List<StorePackage>>>()
            prepareScenario(getOfferings = { pendingAnswer.await() })

            // When
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)

            // Then
            assertEquals(1, offeringsRequests)
            assertEquals(PaywallUiState.Loading, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN a retry still loading WHEN retrying again THEN does not ask the store once more`() =
        runTest(testDispatcher) {
            // Given
            val pendingAnswer = CompletableDeferred<Result<List<StorePackage>>>()
            var storeAnswer: suspend () -> Result<List<StorePackage>> = {
                Result.failure(IllegalStateException("boom"))
            }
            prepareScenario(getOfferings = { storeAnswer() })
            storeAnswer = { pendingAnswer.await() }
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)
            pendingAnswer.complete(Result.success(listOf(monthlyPackage, annualPackage)))

            // Then
            assertEquals(2, offeringsRequests)
            assertIs<PaywallUiState.Success>(viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the plans loaded by a retry WHEN starting the pro journey THEN buys the package of the new load`() =
        runTest(testDispatcher) {
            // Given
            var storeAnswer: Result<List<StorePackage>> = Result.failure(IllegalStateException("boom"))
            prepareScenario(getOfferings = { storeAnswer })
            storeAnswer = Result.success(listOf(monthlyPackage, annualPackage))
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(listOf(annualPackage), purchasedPackages)
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.NavigateReplacingTop(CongratsNavRoute)),
                commands,
            )
        }

    @Test
    fun `GIVEN an empty first load WHEN the retry brings the plans THEN the monthly plan can be bought`() =
        runTest(testDispatcher) {
            // Given
            var storeAnswer: Result<List<StorePackage>> = Result.success(emptyList())
            prepareScenario(getOfferings = { storeAnswer })
            storeAnswer = Result.success(listOf(monthlyPackage, annualPackage))
            viewModel.onEvent(PaywallUiEvent.OnRetryClick)
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertEquals(listOf(monthlyPackage), purchasedPackages)
        }

    @Test
    fun `GIVEN the plans shown WHEN tapping the terms of service THEN opens the terms and tracks the option`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE))

            // Then
            assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
            assertEquals(
                "paywall_legal_link_clicked" to mapOf<String, Any>("option" to "terms_of_service"),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the plans shown WHEN tapping the privacy policy THEN opens the policy and tracks the option`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY))

            // Then
            assertEquals(listOf(openLegal(LegalPage.PRIVACY_POLICY)), commands)
            assertEquals(
                "paywall_legal_link_clicked" to mapOf<String, Any>("option" to "privacy_policy"),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a logged out user WHEN tapping a legal link THEN opens it without asking to log in`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE))

            // Then
            assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
        }

    @Test
    fun `GIVEN the plans failed to load WHEN tapping a legal link THEN opens it and keeps the error state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY))

            // Then
            assertEquals(listOf(openLegal(LegalPage.PRIVACY_POLICY)), commands)
            assertEquals(PaywallUiState.Error, viewModel.uiState.value)
            assertEquals(1, offeringsRequests)
        }

    @Test
    fun `GIVEN the plans still loading WHEN tapping a legal link THEN opens it`() = runTest(testDispatcher) {
        // Given
        val pendingAnswer = CompletableDeferred<Result<List<StorePackage>>>()
        prepareScenario(getOfferings = { pendingAnswer.await() })

        // When
        viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE))

        // Then
        assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
        assertEquals(PaywallUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN a purchase in progress WHEN tapping a legal link THEN stays on the paywall`() = runTest(testDispatcher) {
        // Given
        val pendingPurchase = CompletableDeferred<Result<Unit>>()
        prepareScenario(purchaseResult = { pendingPurchase.await() })
        viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

        // When
        viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE))

        // Then
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.none { it.first == "paywall_legal_link_clicked" })
    }

    @Test
    fun `GIVEN a restore in progress WHEN tapping a legal link THEN stays on the paywall`() = runTest(testDispatcher) {
        // Given
        val pendingRestore = CompletableDeferred<Result<Unit>>()
        prepareScenario(restoreResult = { pendingRestore.await() })
        viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

        // When
        viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY))

        // Then
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.none { it.first == "paywall_legal_link_clicked" })
    }

    @Test
    fun `GIVEN a legal link ignored during a purchase WHEN tapping it after the purchase failed THEN opens it`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(purchaseResult = { pendingPurchase.await() })
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE))
            pendingPurchase.complete(Result.failure(IllegalStateException("boom")))

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE))

            // Then
            assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
        }

    @Test
    fun `GIVEN a purchase the user cancelled WHEN tapping a legal link THEN opens it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(purchaseResult = { Result.failure(BillingException.UserCancelled()) })
        viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

        // When
        viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY))

        // Then
        assertEquals(listOf(openLegal(LegalPage.PRIVACY_POLICY)), commands)
    }

    @Test
    fun `GIVEN the web WHEN tapping the terms of service THEN opens the page of the site and navigates nowhere`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE))

            // Then
            assertEquals(listOf<PaywallUiAction>(PaywallUiAction.OpenLink(LegalUrl.TERMS_OF_SERVICE)), actions)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a checkout running on the web WHEN tapping a legal link THEN still opens the page of the site`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Web,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY))

            // Then
            assertEquals(listOf<PaywallUiAction>(PaywallUiAction.OpenLink(LegalUrl.PRIVACY_POLICY)), actions)
            assertTrue(commands.isEmpty())
            assertEquals(
                "paywall_legal_link_clicked" to mapOf<String, Any>("option" to "privacy_policy"),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a legal link just tapped WHEN tapping it again THEN opens the page only once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val link = PaywallLegalLink.TERMS_OF_SERVICE
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(link))

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(link))

            // Then
            assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
        }

    @Test
    fun `GIVEN a legal link tapped half a second ago WHEN tapping it again THEN still ignores the tap`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val link = PaywallLegalLink.PRIVACY_POLICY
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(link))
            advanceTimeBy(halfRepeatGuard)
            runCurrent()

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(link))

            // Then
            assertEquals(listOf(openLegal(LegalPage.PRIVACY_POLICY)), commands)
        }

    @Test
    fun `GIVEN a legal link tapped more than a second ago WHEN tapping it again THEN opens the page again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val link = PaywallLegalLink.TERMS_OF_SERVICE
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(link))
            advanceTimeBy(pastRepeatGuard)
            runCurrent()

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(link))

            // Then
            assertEquals(
                listOf(
                    openLegal(LegalPage.TERMS_OF_SERVICE),
                    openLegal(LegalPage.TERMS_OF_SERVICE),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN the terms just tapped WHEN tapping the privacy policy THEN ignores it until the guard ends`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE))

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY))

            // Then
            assertEquals(listOf(openLegal(LegalPage.TERMS_OF_SERVICE)), commands)
        }

    @Test
    fun `GIVEN a legal link tap ignored as a repeat WHEN checking the analytics THEN tracked only the first`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val link = PaywallLegalLink.TERMS_OF_SERVICE
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(link))
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(link))

            // When
            val legalLinkEvents = trackedEvents.filter { it.first == "paywall_legal_link_clicked" }

            // Then
            assertEquals(1, legalLinkEvents.size)
        }

    @Test
    fun `GIVEN the web watches the actions WHEN tapping a legal link THEN receives the link to open`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Web)
            val watchedActions = mutableListOf<PaywallUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            viewModel.onEvent(PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY))

            // Then
            assertEquals(
                listOf<PaywallUiAction>(PaywallUiAction.OpenLink(LegalUrl.PRIVACY_POLICY)),
                watchedActions,
            )
        }

    @Test
    fun `GIVEN the plans just shown WHEN reading the state THEN no billing operation runs`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = viewModel.uiState.value

        // Then
        val success = assertIs<PaywallUiState.Success>(state)
        assertNull(success.billingOperation)
        assertFalse(success.isPurchasing)
    }

    @Test
    fun `GIVEN a purchase waiting for its result WHEN reading the state THEN the operation is the purchase`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(purchaseResult = { pendingPurchase.await() })
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            val state = viewModel.uiState.value

            // Then
            val success = assertIs<PaywallUiState.Success>(state)
            assertEquals(PaywallBillingOperation.PURCHASE, success.billingOperation)
            assertTrue(success.isPurchasing)
        }

    @Test
    fun `GIVEN a restore waiting for its result WHEN reading the state THEN the operation is the restore`() =
        runTest(testDispatcher) {
            // Given
            val pendingRestore = CompletableDeferred<Result<Unit>>()
            prepareScenario(restoreResult = { pendingRestore.await() })
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // When
            val state = viewModel.uiState.value

            // Then
            val success = assertIs<PaywallUiState.Success>(state)
            assertEquals(PaywallBillingOperation.RESTORE, success.billingOperation)
            assertTrue(success.isPurchasing)
        }

    @Test
    fun `GIVEN a purchase waiting for its result WHEN it succeeds THEN no billing operation runs anymore`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(purchaseResult = { pendingPurchase.await() })
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            pendingPurchase.complete(Result.success(Unit))

            // Then
            assertNull(assertIs<PaywallUiState.Success>(viewModel.uiState.value).billingOperation)
        }

    @Test
    fun `GIVEN a purchase waiting for its result WHEN it fails later THEN no billing operation runs anymore`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(purchaseResult = { pendingPurchase.await() })
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            pendingPurchase.complete(Result.failure(BillingException.UserCancelled()))

            // Then
            val success = assertIs<PaywallUiState.Success>(viewModel.uiState.value)
            assertNull(success.billingOperation)
            assertFalse(success.isPurchasing)
        }

    @Test
    fun `GIVEN a restore waiting for its result WHEN it succeeds THEN no billing operation runs anymore`() =
        runTest(testDispatcher) {
            // Given
            val pendingRestore = CompletableDeferred<Result<Unit>>()
            prepareScenario(restoreResult = { pendingRestore.await() })
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // When
            pendingRestore.complete(Result.success(Unit))

            // Then
            assertNull(assertIs<PaywallUiState.Success>(viewModel.uiState.value).billingOperation)
        }

    @Test
    fun `GIVEN a restore waiting for its result WHEN it fails THEN no billing operation runs anymore`() =
        runTest(testDispatcher) {
            // Given
            val pendingRestore = CompletableDeferred<Result<Unit>>()
            prepareScenario(restoreResult = { pendingRestore.await() })
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // When
            pendingRestore.complete(Result.failure(BillingException.RestorePurchaseFailed()))

            // Then
            assertNull(assertIs<PaywallUiState.Success>(viewModel.uiState.value).billingOperation)
        }

    @Test
    fun `GIVEN a logged out user WHEN starting the pro journey THEN no billing operation runs`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // Then
            assertNull(assertIs<PaywallUiState.Success>(viewModel.uiState.value).billingOperation)
        }

    @Test
    fun `GIVEN a logged out user WHEN restoring purchases THEN no billing operation runs`() = runTest(testDispatcher) {
        // Given
        prepareScenario(userId = null)

        // When
        viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

        // Then
        assertNull(assertIs<PaywallUiState.Success>(viewModel.uiState.value).billingOperation)
    }

    @Test
    fun `GIVEN an annual purchase waiting on desktop WHEN reopening the checkout THEN opens and tracks the annual`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(annualPackage), reopenedCheckouts)
            assertEquals(
                listOf(
                    AnalyticsEventNames.PAYWALL_CHECKOUT_REOPENED to mapOf<String, Any>(
                        AnalyticsParams.SUBSCRIPTION_PLAN to "annual",
                        AnalyticsParams.STORE to "desktop",
                    ),
                ),
                reopenEvents(),
            )
        }

    @Test
    fun `GIVEN a monthly purchase waiting on the web WHEN reopening the checkout THEN opens and tracks the monthly`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Web,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(monthlyPackage), reopenedCheckouts)
            assertEquals(
                listOf(
                    AnalyticsEventNames.PAYWALL_CHECKOUT_REOPENED to mapOf<String, Any>(
                        AnalyticsParams.SUBSCRIPTION_PLAN to "monthly",
                        AnalyticsParams.STORE to "web",
                    ),
                ),
                reopenEvents(),
            )
        }

    @Test
    fun `GIVEN a purchase waiting for its result WHEN reopening the checkout THEN does not start a second purchase`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(annualPackage), purchasedPackages)
            assertEquals(
                1,
                trackedEvents.count { it.first == AnalyticsEventNames.PURCHASE_STARTED },
            )
        }

    @Test
    fun `GIVEN a purchase waiting for its result WHEN reopening the checkout THEN the operation stays the purchase`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(
                PaywallBillingOperation.PURCHASE,
                assertIs<PaywallUiState.Success>(viewModel.uiState.value).billingOperation,
            )
        }

    @Test
    fun `GIVEN an annual purchase waiting then monthly selected WHEN reopening the checkout THEN opens the annual`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(annualPackage), reopenedCheckouts)
            assertEquals(
                listOf<Any>("annual"),
                reopenEvents().map { it.second[AnalyticsParams.SUBSCRIPTION_PLAN] },
            )
        }

    @Test
    fun `GIVEN a checkout reopened WHEN the purchase succeeds THEN opens congrats and no billing operation runs`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // When
            pendingPurchase.complete(Result.success(Unit))

            // Then
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.NavigateReplacingTop(CongratsNavRoute)),
                commands,
            )
            assertNull(assertIs<PaywallUiState.Success>(viewModel.uiState.value).billingOperation)
        }

    @Test
    fun `GIVEN no purchase ever started WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Desktop.Windows)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
        }

    @Test
    fun `GIVEN a logged out user who tried to buy WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                platform = Platform.Desktop.Windows,
                userId = null,
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
        }

    @Test
    fun `GIVEN a restore waiting for its result WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            val pendingRestore = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                restoreResult = { pendingRestore.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
            assertEquals(
                PaywallBillingOperation.RESTORE,
                assertIs<PaywallUiState.Success>(viewModel.uiState.value).billingOperation,
            )
        }

    @Test
    fun `GIVEN a restore waiting after a failed purchase WHEN reopening the checkout THEN opens nothing`() =
        runTest(testDispatcher) {
            // Given
            val pendingRestore = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { Result.failure(BillingException.UserCancelled()) },
                restoreResult = { pendingRestore.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            viewModel.onEvent(PaywallUiEvent.OnRestorePurchases)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
        }

    @Test
    fun `GIVEN a purchase that already succeeded WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(platform = Platform.Desktop.Windows)
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
        }

    @Test
    fun `GIVEN a purchase that already failed WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { Result.failure(BillingException.UserCancelled()) },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
        }

    @Test
    fun `GIVEN a purchase waiting that fails later WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            pendingPurchase.complete(Result.failure(BillingException.UserCancelled()))

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
        }

    @Test
    fun `GIVEN the plans still loading WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            val pendingAnswer = CompletableDeferred<Result<List<StorePackage>>>()
            prepareScenario(getOfferings = { pendingAnswer.await() })

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
            assertEquals(PaywallUiState.Loading, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN the plans failed to load WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(getOfferings = { Result.failure(IllegalStateException("boom")) })

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
            assertEquals(PaywallUiState.Error, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN a monthly purchase waiting after a failed annual WHEN reopening the checkout THEN opens the monthly`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            var purchase: suspend () -> Result<Unit> = { Result.failure(BillingException.UserCancelled()) }
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { purchase() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            purchase = { pendingPurchase.await() }
            viewModel.onEvent(PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly))
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(monthlyPackage), reopenedCheckouts)
        }

    @Test
    fun `GIVEN the checkout just reopened WHEN tapping again THEN opens and tracks it only once`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(annualPackage), reopenedCheckouts)
            assertEquals(1, reopenEvents().size)
        }

    @Test
    fun `GIVEN the checkout reopened half a second ago WHEN tapping again THEN still ignores the tap`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)
            advanceTimeBy(halfRepeatGuard)
            runCurrent()

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(annualPackage), reopenedCheckouts)
            assertEquals(1, reopenEvents().size)
        }

    @Test
    fun `GIVEN the checkout reopened over a second ago WHEN tapping again THEN opens and tracks it again`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)
            advanceTimeBy(pastRepeatGuard)
            runCurrent()

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(annualPackage, annualPackage), reopenedCheckouts)
            assertEquals(2, reopenEvents().size)
            assertEquals(listOf(annualPackage), purchasedPackages)
        }

    @Test
    fun `GIVEN a checkout that fails to open WHEN reopening the checkout THEN does not track it`() =
        runTest(testDispatcher) {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.Windows,
                purchaseResult = { pendingPurchase.await() },
                reopenResult = Result.failure(IllegalStateException("no browser")),
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)

            // Then
            assertEquals(listOf(annualPackage), reopenedCheckouts)
            assertTrue(reopenEvents().isEmpty())
        }

    private fun reopenEvents(): List<Pair<String, Map<String, Any>>> =
        trackedEvents.filter { it.first == AnalyticsEventNames.PAYWALL_CHECKOUT_REOPENED }

    @Test
    fun `GIVEN a purchase waiting on a store sheet WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Android,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            runCurrent()

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)
            runCurrent()

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
        }

    @Test
    fun `GIVEN a purchase waiting on the Mac App Store WHEN reopening the checkout THEN opens and tracks nothing`() =
        runTest {
            // Given
            val pendingPurchase = CompletableDeferred<Result<Unit>>()
            prepareScenario(
                platform = Platform.Desktop.MacOs,
                purchaseResult = { pendingPurchase.await() },
            )
            viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
            runCurrent()

            // When
            viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)
            runCurrent()

            // Then
            assertTrue(reopenedCheckouts.isEmpty())
            assertTrue(reopenEvents().isEmpty())
        }

    @Test
    fun `GIVEN a checkout that fails to open WHEN reopening the checkout THEN shows the error`() = runTest {
        // Given
        val pendingPurchase = CompletableDeferred<Result<Unit>>()
        prepareScenario(
            platform = Platform.Desktop.Windows,
            purchaseResult = { pendingPurchase.await() },
            reopenResult = Result.failure(BillingException.NetworkError()),
        )
        viewModel.onEvent(PaywallUiEvent.OnStartProJourneyClick)
        runCurrent()

        // When
        viewModel.onEvent(PaywallUiEvent.OnReopenCheckoutClick)
        runCurrent()

        // Then
        assertIs<PaywallUiAction.ShowError>(actions.single())
    }

    // Why: what each platform's real billing binding says, except the jvm target on a Mac, which a test asks for.
    private fun getDefaultCheckoutKind(platform: Platform): CheckoutKind = when (platform) {
        Platform.Web, Platform.Desktop.Linux, Platform.Desktop.Windows -> CheckoutKind.BROWSER_TAB
        Platform.Android, Platform.Ios, Platform.Desktop.MacOs -> CheckoutKind.STORE_SHEET
    }

    private fun openLegal(page: LegalPage): NavigationCommand = NavigationCommand.Navigate(
        LegalDocumentNavRoute(
            page = page,
            anchor = null,
        ),
    )

    private fun TestScope.prepareScenario(
        platform: Platform = Platform.Android,
        checkoutKind: CheckoutKind = getDefaultCheckoutKind(platform),
        userId: String? = "user-1",
        authenticatedUserId: suspend () -> String? = { userId },
        getOfferings: suspend () -> Result<List<StorePackage>> = {
            Result.success(listOf(monthlyPackage, annualPackage))
        },
        purchaseResult: suspend () -> Result<Unit> = { Result.success(Unit) },
        restoreResult: suspend () -> Result<Unit> = { Result.success(Unit) },
        reopenResult: Result<Unit> = Result.success(Unit),
    ) {
        val navigator = Navigator()
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        val recordedPurchases = mutableListOf<StorePackage>()
        val recordedReopenedCheckouts = mutableListOf<StorePackage>()
        reopenedCheckouts = recordedReopenedCheckouts
        trackedEvents = recordedEvents
        purchasedPackages = recordedPurchases
        isProUser = MutableStateFlow(false)
        paywallImpressions = 0
        offeringsRequests = 0
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        viewModel = PaywallViewModel(
            getPurchaseResultUseCase = { storePackage ->
                recordedPurchases += storePackage
                purchaseResult()
            },
            getRestorePurchaseResultUseCase = { restoreResult() },
            reopenCheckoutUseCase = { storePackage ->
                recordedReopenedCheckouts += storePackage
                reopenResult
            },
            getAuthenticatedUserId = { authenticatedUserId() },
            exceptionMapper = PaywallExceptionMapper(),
            analyticsReasonMapper = PaywallAnalyticsReasonMapper(),
            observeIsProUser = { isProUser },
            navigator = navigator,
            checkoutKind = checkoutKind,
            platform = platform,
            route = route,
            factory = PaywallUiStateFactory(
                getOfferingsResult = {
                    offeringsRequests++
                    getOfferings()
                },
                getMaxFreeNotesAmount = GetMaxFreeNotesAmountUseCase(FakeGetIntRemoteConfig()),
                observeIsChapterListeningEnabled = { flowOf(false) },
                rewardedAdService = FakeRewardedAdService(
                    isSupported = true,
                    showResult = RewardedAdResult.Dismissed,
                    availability = RewardedAdAvailability.IDLE,
                ),
            ),
            trackCustomPaywallImpression = { paywallImpressions++ },
            trackEvent = { name, params -> recordedEvents += name to params },
        )
        actions = mutableListOf<PaywallUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
    }
}

private class FakeGetIntRemoteConfig : GetIntRemoteConfig {
    override suspend fun invoke(
        key: String,
        default: Int,
    ): Int = default
}
