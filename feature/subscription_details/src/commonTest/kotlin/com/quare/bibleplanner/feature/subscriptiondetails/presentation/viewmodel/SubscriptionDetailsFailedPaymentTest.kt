package com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel

import com.quare.bibleplanner.core.date.toTimestampIn
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.ads.domain.model.RewardedAdAvailability
import com.quare.bibleplanner.core.provider.ads.domain.model.RewardedAdResult
import com.quare.bibleplanner.core.provider.ads.testing.FakeRewardedAdService
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.PlanChangeOutcome
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ChangeSubscriptionPlan
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObservePendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.usecase.UndoSubscriptionPlanChange
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.FailedPaymentUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.ProPerk
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsDialog
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiAction
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class SubscriptionDetailsFailedPaymentTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val withinRepeatGuard = 900.milliseconds
    private val pastRepeatGuard = 1100.milliseconds

    // Longer than the state is kept after the screen stops observing it.
    private val awayFromScreen = 10.seconds
    private val renewalDate = LocalDateTime(
        year = 2027,
        month = 1,
        day = 10,
        hour = 9,
        minute = 30,
    )

    // Late enough in UTC to be the next day in Tokyo.
    private val proEndDate = LocalDateTime(
        year = 2027,
        month = 1,
        day = 17,
        hour = 20,
        minute = 0,
    )
    private val proEndDateInTokyo = LocalDateTime(
        year = 2027,
        month = 1,
        day = 18,
        hour = 5,
        minute = 0,
    )
    private val tokyo = TimeZoneContext.System.get("Asia/Tokyo")
    private val failedPayment = FailedPayment(
        detectedTimestamp = renewalDate.toTimestampIn(TimeZone.UTC),
        proEndTimestamp = proEndDate.toTimestampIn(TimeZone.UTC),
    )
    private val laterFailedPayment = failedPayment.copy(detectedTimestamp = failedPayment.detectedTimestamp + 1)
    private val paidPro = SubscriptionStatus.Pro(
        planType = ProPlanType.MONTHLY,
        productIdentifier = PRODUCT,
        purchaseTimestamp = null,
        expirationTimestamp = renewalDate.toTimestampIn(TimeZone.UTC),
        willRenew = true,
        store = PurchaseStore.PLAY_STORE,
        managementUrl = null,
        failedPayment = null,
    )
    private val failedPro = paidPro.copy(failedPayment = failedPayment)
    private val ended = SubscriptionStatus.EndedByFailedPayment(
        productIdentifier = PRODUCT,
        store = PurchaseStore.PLAY_STORE,
        managementUrl = null,
        failedPayment = failedPayment,
    )
    private val isOnline = MutableStateFlow(true)
    private val deviceTimeZone = MutableStateFlow<TimeZone>(TimeZone.UTC)
    private val tracked = mutableListOf<Pair<String, Map<String, Any>>>()
    private val actions = mutableListOf<SubscriptionDetailsUiAction>()
    private lateinit var statusFlow: MutableStateFlow<SubscriptionStatus?>
    private lateinit var viewModel: SubscriptionDetailsViewModel
    private lateinit var stateObserver: Job

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN Pro with a failed payment WHEN observing THEN warns with the last day of Pro and the payment page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)

            // When
            val state = loadedState()

            // Then
            assertEquals(
                expected = FailedPaymentUiModel(
                    proEndDate = proEndDate,
                    hasPaymentPage = true,
                ),
                actual = state.failedPayment,
            )
        }

    @Test
    fun `GIVEN Pro with a failed payment WHEN observing THEN expires on the last day of Pro and not at the renewal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)

            // When
            val state = loadedState()

            // Then
            assertEquals(
                expected = proEndDate,
                actual = state.expirationDate,
            )
        }

    @Test
    fun `GIVEN a failed payment without a known last day WHEN observing THEN keeps the expiration date`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro.copy(failedPayment = failedPayment.copy(proEndTimestamp = null)))

            // When
            val state = loadedState()

            // Then
            assertEquals(
                expected = FailedPaymentUiModel(
                    proEndDate = null,
                    hasPaymentPage = true,
                ),
                actual = state.failedPayment,
            )
            assertEquals(
                expected = renewalDate,
                actual = state.expirationDate,
            )
        }

    @Test
    fun `GIVEN a failed payment without a payment page WHEN observing THEN warns that there is no page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = failedPro,
                hasPaymentPage = false,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                expected = FailedPaymentUiModel(
                    proEndDate = proEndDate,
                    hasPaymentPage = false,
                ),
                actual = state.failedPayment,
            )
        }

    @Test
    fun `GIVEN a failed payment WHEN the device moves to another time zone THEN shows the last day there`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)

            // When
            deviceTimeZone.value = tokyo

            // Then
            val state = loadedState()
            assertEquals(
                expected = listOf(proEndDateInTokyo, proEndDateInTokyo),
                actual = listOf(state.failedPayment?.proEndDate, state.expirationDate),
            )
        }

    @Test
    fun `GIVEN Pro with a failed payment WHEN tapping switch THEN offers opens and tracks no switch`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // Then
            val state = loadedState()
            assertNull(state.planSwitch)
            assertNull(state.dialog)
            assertTrue(trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CLICKED).isEmpty())
        }

    @Test
    fun `GIVEN the plan switch confirmation WHEN the payment fails THEN it closes`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = paidPro)
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)
        assertEquals(
            expected = SubscriptionDetailsDialog.CONFIRM_PLAN_SWITCH,
            actual = loadedState().dialog,
        )

        // When
        statusFlow.value = failedPro

        // Then
        assertNull(loadedState().dialog)
    }

    @Test
    fun `GIVEN a switch confirmation closed by a failed payment WHEN the payment goes through THEN it stays closed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = paidPro)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)
            statusFlow.value = failedPro

            // When
            statusFlow.value = paidPro

            // Then
            assertNull(loadedState().dialog)
        }

    @Test
    fun `GIVEN a failed payment with the renewal on WHEN tapping cancel THEN opens the cancel confirmation`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // Then
            assertEquals(
                expected = SubscriptionDetailsDialog.CONFIRM_CANCEL,
                actual = loadedState().dialog,
            )
        }

    @Test
    fun `GIVEN the cancel confirmation WHEN the payment fails THEN it stays open`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = paidPro)
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

        // When
        statusFlow.value = failedPro

        // Then
        assertEquals(
            expected = SubscriptionDetailsDialog.CONFIRM_CANCEL,
            actual = loadedState().dialog,
        )
    }

    @Test
    fun `GIVEN a failed payment with the renewal off WHEN tapping cancel THEN opens nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro.copy(willRenew = false))

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // Then
            assertNull(loadedState().dialog)
        }

    @Test
    fun `GIVEN Pro ended by a failed payment WHEN observing THEN shows the free state with the warning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = ended)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                expected = SubscriptionDetailsUiState.Free(
                    perks = ProPerk.entries,
                    failedPayment = FailedPaymentUiModel(
                        proEndDate = proEndDate,
                        hasPaymentPage = true,
                    ),
                ),
                actual = state,
            )
        }

    @Test
    fun `GIVEN Pro with a failed payment WHEN it goes through THEN the warning leaves and the switch returns`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)

            // When
            statusFlow.value = paidPro

            // Then
            val state = loadedState()
            assertNull(state.failedPayment)
            assertNotNull(state.planSwitch)
            assertEquals(
                expected = renewalDate,
                actual = state.expirationDate,
            )
        }

    @Test
    fun `GIVEN Pro ended by a failed payment WHEN the payment goes through THEN shows Pro without the warning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = ended)

            // When
            statusFlow.value = paidPro

            // Then
            assertNull(loadedState().failedPayment)
        }

    @Test
    fun `GIVEN a Google Play plan with a failed payment WHEN updating the payment THEN opens and tracks its page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertPaymentPageOpened(
                url = PLAY_PAYMENT_URL,
                store = "play_store",
                isPro = true,
            )
        }

    @Test
    fun `GIVEN an App Store plan with a failed payment WHEN updating the payment THEN opens its page as a link`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = failedPro.copy(store = PurchaseStore.APP_STORE),
                appStore = PurchaseStore.APP_STORE,
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertPaymentPageOpened(
                url = APP_STORE_PAYMENT_URL,
                store = "app_store",
                isPro = true,
            )
        }

    @Test
    fun `GIVEN a website plan seen in an app WHEN updating the payment THEN opens its page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro.copy(store = PurchaseStore.WEB))

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertPaymentPageOpened(
                url = WEB_PAYMENT_URL,
                store = "web",
                isPro = true,
            )
        }

    @Test
    fun `GIVEN Pro ended by a failed payment WHEN updating the payment THEN opens and tracks its page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = ended)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertPaymentPageOpened(
                url = PLAY_PAYMENT_URL,
                store = "play_store",
                isPro = false,
            )
        }

    @Test
    fun `GIVEN the payment page opened under a second ago WHEN updating it again THEN opens and tracks it once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)
            advanceTimeBy(withinRepeatGuard)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 1)
        }

    @Test
    fun `GIVEN the payment page opened over a second ago WHEN updating it again THEN opens and tracks it twice`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)
            advanceTimeBy(pastRepeatGuard)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 2)
        }

    @Test
    fun `GIVEN Pro without a failed payment WHEN updating the payment THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = paidPro)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 0)
        }

    @Test
    fun `GIVEN a free user WHEN updating the payment THEN opens and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = SubscriptionStatus.Free)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

        // Then
        assertOpenedAndTracked(times = 0)
    }

    @Test
    fun `GIVEN the payment went through WHEN updating the payment THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)
            statusFlow.value = paidPro

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 0)
        }

    @Test
    fun `GIVEN Pro without a payment page WHEN updating the payment THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = failedPro,
                hasPaymentPage = false,
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 0)
        }

    @Test
    fun `GIVEN Pro ended without a payment page WHEN updating the payment THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = ended,
                hasPaymentPage = false,
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 0)
        }

    @Test
    fun `GIVEN Pro with a failed payment and no connection WHEN updating the payment THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)
            isOnline.value = false

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 0)
        }

    @Test
    fun `GIVEN Pro ended and no connection WHEN updating the payment THEN still opens and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = ended)
            isOnline.value = false

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 1)
        }

    @Test
    fun `GIVEN an undo waits on the store WHEN updating the payment THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = failedPro,
                hasPendingChange = true,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)
            assertTrue(loadedState().isBusy)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 0)
        }

    @Test
    fun `GIVEN the details were dismissed WHEN updating the payment THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 0)
        }

    @Test
    fun `GIVEN Pro ended and see Pro was tapped WHEN updating the payment THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = ended)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSeeProClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUpdatePaymentClick)

            // Then
            assertOpenedAndTracked(times = 0)
        }

    @Test
    fun `GIVEN Pro with a paid renewal WHEN the payment fails THEN tracks the warning once as Pro`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = paidPro)
            assertTrue(shownWarnings().isEmpty())

            // When
            statusFlow.value = failedPro

            // Then
            assertEquals(
                expected = listOf(
                    paymentFailedParams(
                        store = "play_store",
                        isPro = true,
                    ),
                ),
                actual = shownWarnings(),
            )
        }

    @Test
    fun `GIVEN Pro ended by a failed payment WHEN observing THEN tracks the warning once without Pro`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = ended)

            // When
            val warnings = shownWarnings()

            // Then
            assertEquals(
                expected = listOf(
                    paymentFailedParams(
                        store = "play_store",
                        isPro = false,
                    ),
                ),
                actual = warnings,
            )
        }

    @Test
    fun `GIVEN a failed payment on Windows WHEN observing THEN tracks no warning`() = runTest(testDispatcher) {
        // Given
        // Why: the Windows app doesn't draw the warning yet, so nobody there sees it.
        prepareScenario(
            status = ended,
            platform = Platform.Desktop.Windows,
        )

        // When
        val warnings = shownWarnings()

        // Then
        assertEquals(emptyList(), warnings)
    }

    @Test
    fun `GIVEN a warning shown WHEN a refresh moves the last day of the same failure THEN tracks it no more`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)

            // When
            statusFlow.value = failedPro.copy(failedPayment = failedPayment.copy(proEndTimestamp = null))

            // Then
            assertEquals(
                expected = 1,
                actual = shownWarnings().size,
            )
        }

    @Test
    fun `GIVEN a warning shown WHEN the same failure ends Pro THEN tracks it no more`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = failedPro)

        // When
        statusFlow.value = ended

        // Then
        assertEquals(
            expected = 1,
            actual = shownWarnings().size,
        )
    }

    @Test
    fun `GIVEN a warning shown WHEN coming back to the screen after a while THEN tracks it no more`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)
            stateObserver.cancel()
            advanceTimeBy(awayFromScreen)

            // When
            backgroundScope.launch { viewModel.uiState.collect {} }

            // Then
            assertEquals(
                expected = 1,
                actual = shownWarnings().size,
            )
        }

    @Test
    fun `GIVEN a failure that was paid WHEN a later payment fails THEN tracks the warning again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = failedPro)
            statusFlow.value = paidPro

            // When
            statusFlow.value = paidPro.copy(failedPayment = laterFailedPayment)

            // Then
            assertEquals(
                expected = 2,
                actual = shownWarnings().size,
            )
        }

    private fun loadedState(): SubscriptionDetailsUiState.Loaded = assertIs(viewModel.uiState.value)

    private fun trackedParams(name: String): List<Map<String, Any>> = tracked
        .filter { (trackedName, _) -> trackedName == name }
        .map { (_, params) -> params }

    private fun shownWarnings(): List<Map<String, Any>> =
        trackedParams(AnalyticsEventNames.PAYMENT_FAILED_WARNING_SHOWN)

    private fun paymentFailedParams(
        store: String,
        isPro: Boolean,
    ): Map<String, Any> = mapOf(
        AnalyticsParams.SOURCE to "subscription_details",
        AnalyticsParams.STORE to store,
        AnalyticsParams.IS_PRO to isPro,
    )

    private fun assertPaymentPageOpened(
        url: String,
        store: String,
        isPro: Boolean,
    ) {
        assertEquals(
            expected = listOf<SubscriptionDetailsUiAction>(SubscriptionDetailsUiAction.OpenLink(url)),
            actual = actions,
        )
        assertEquals(
            expected = listOf(
                paymentFailedParams(
                    store = store,
                    isPro = isPro,
                ),
            ),
            actual = trackedParams(AnalyticsEventNames.PAYMENT_FAILED_UPDATE_CLICKED),
        )
    }

    private fun assertOpenedAndTracked(times: Int) {
        val openPage: SubscriptionDetailsUiAction = SubscriptionDetailsUiAction.OpenLink(PLAY_PAYMENT_URL)
        assertEquals(
            expected = List(times) { openPage },
            actual = actions,
        )
        assertEquals(
            expected = times,
            actual = trackedParams(AnalyticsEventNames.PAYMENT_FAILED_UPDATE_CLICKED).size,
        )
    }

    private fun createPaymentPageUrlOrNull(status: SubscriptionStatus): String? {
        val store = when (status) {
            SubscriptionStatus.Free -> null
            is SubscriptionStatus.Pro -> status.store
            is SubscriptionStatus.EndedByFailedPayment -> status.store
        }
        return when (store) {
            PurchaseStore.PLAY_STORE -> PLAY_PAYMENT_URL
            PurchaseStore.APP_STORE -> APP_STORE_PAYMENT_URL
            PurchaseStore.WEB -> WEB_PAYMENT_URL
            null -> null
        }
    }

    private fun TestScope.prepareScenario(
        status: SubscriptionStatus,
        appStore: PurchaseStore = PurchaseStore.PLAY_STORE,
        hasPaymentPage: Boolean = true,
        hasPendingChange: Boolean = false,
        platform: Platform = Platform.Android,
    ) {
        statusFlow = MutableStateFlow(status)
        val pendingChange = PendingPlanChange(
            targetPlan = ProPlanType.ANNUAL,
            fromProductIdentifier = PRODUCT,
            effectiveTimestamp = renewalDate.toTimestampIn(TimeZone.UTC),
        ).takeIf { hasPendingChange }
        viewModel = SubscriptionDetailsViewModel(
            navigator = Navigator(),
            changeSubscriptionPlan = ChangeSubscriptionPlan { Result.success(PlanChangeOutcome.APPLIED) },
            // The store's sheet stays open, which keeps the screen busy.
            undoSubscriptionPlanChange = UndoSubscriptionPlanChange { awaitCancellation() },
            appSubscriptionCatalog = SingleProductCatalog(
                store = appStore,
                product = PRODUCT,
            ),
            localDateTimeProvider = { timestamp ->
                Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(deviceTimeZone.value)
            },
            currentTimestampProvider = { renewalDate.toTimestampIn(TimeZone.UTC) },
            platform = platform,
            getPaymentPageUrl = { pageStatus -> createPaymentPageUrlOrNull(pageStatus).takeIf { hasPaymentPage } },
            rewardedAdService = FakeRewardedAdService(
                isSupported = true,
                showResult = RewardedAdResult.Dismissed,
                availability = RewardedAdAvailability.IDLE,
            ),
            getSubscriptionStatusFlow = GetSubscriptionStatusFlowUseCase { statusFlow },
            getOfferings = GetOfferingsResultUseCase { Result.success(emptyList()) },
            observePendingPlanChange = ObservePendingPlanChange { MutableStateFlow(pendingChange) },
            observeSystemTimeZone = { deviceTimeZone },
            networkConnectivityObserver = NetworkConnectivityObserver { isOnline },
            trackEvent = TrackEvent { name, params -> tracked += name to params },
        )
        backgroundScope.launch { viewModel.uiAction.collect(actions::add) }
        stateObserver = backgroundScope.launch { viewModel.uiState.collect {} }
    }

    private companion object {
        const val PRODUCT = "bibleplanner_pro:monthly"
        const val PLAY_PAYMENT_URL = "https://example.com/payment/play"
        const val APP_STORE_PAYMENT_URL = "https://example.com/payment/apple"
        const val WEB_PAYMENT_URL = "https://example.com/payment/web"
    }
}

private class SingleProductCatalog(
    override val store: PurchaseStore,
    private val product: String,
) : AppSubscriptionCatalog {
    override fun isSold(productIdentifier: String): Boolean = productIdentifier == product
}
