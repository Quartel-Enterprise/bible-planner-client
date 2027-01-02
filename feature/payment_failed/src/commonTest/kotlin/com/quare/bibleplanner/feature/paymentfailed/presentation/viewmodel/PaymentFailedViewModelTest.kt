package com.quare.bibleplanner.feature.paymentfailed.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.feature.paymentfailed.presentation.model.PaymentFailedUiAction
import com.quare.bibleplanner.feature.paymentfailed.presentation.model.PaymentFailedUiEvent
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class PaymentFailedViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val route = PaymentFailedNavRoute(
        isProEnded = false,
        proEndDate = "2027-01-15",
        hasPaymentPage = true,
    )
    private val failedPayment = FailedPayment(
        detectedTimestamp = 1_800_000_000_000L,
        proEndTimestamp = null,
    )
    private val failedStatus = createPro(failedPayment)
    private val paidStatus = createPro(failedPayment = null)
    private val endedStatus = SubscriptionStatus.EndedByFailedPayment(
        productIdentifier = PRODUCT_ID,
        store = PurchaseStore.APP_STORE,
        managementUrl = null,
        failedPayment = failedPayment,
    )
    private lateinit var viewModel: PaymentFailedViewModel
    private lateinit var status: MutableStateFlow<SubscriptionStatus?>
    private lateinit var actions: MutableList<PaymentFailedUiAction>
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a payment page WHEN updating the payment THEN opens the page and closes the notice`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // Then
            assertEquals(
                expected = listOf<PaymentFailedUiAction>(PaymentFailedUiAction.OpenLink(PAYMENT_PAGE_URL)),
                actual = actions,
            )
            assertCommands(NavigationCommand.NavigateBackFrom(route))
        }

    @Test
    fun `GIVEN no payment page WHEN updating the payment THEN the subscription page takes the place of the notice`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(paymentPageUrl = null)

            // When
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // Then
            assertTrue(actions.isEmpty())
            assertCommands(
                NavigationCommand.NavigateBackFrom(route),
                NavigationCommand.NavigateOrPopTo(SubscriptionDetailsNavRoute),
            )
        }

    @Test
    fun `GIVEN a Pro with a failed payment WHEN updating the payment THEN tracks the click with its store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // Then
            assertEquals(
                expected = listOf(
                    createUpdateClickedEvent(
                        store = "play_store",
                        isPro = true,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN an ended Pro with no payment page WHEN updating the payment THEN tracks the click as not Pro`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                initialStatus = endedStatus,
                paymentPageUrl = null,
            )

            // When
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // Then
            assertEquals(
                expected = listOf(
                    createUpdateClickedEvent(
                        store = "app_store",
                        isPro = false,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the notice WHEN dismissing it THEN tracks the dismissal and closes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)

        // Then
        assertTrackedNames(AnalyticsEventNames.PAYMENT_FAILED_NOTICE_DISMISSED)
        assertCommands(NavigationCommand.NavigateBackFrom(route))
    }

    @Test
    fun `GIVEN a payment being updated WHEN tapping update again THEN only the first tap counts`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // When
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // Then
            assertEquals(
                expected = 1,
                actual = actions.size,
            )
            assertTrackedNames(AnalyticsEventNames.PAYMENT_FAILED_UPDATE_CLICKED)
            assertCommands(NavigationCommand.NavigateBackFrom(route))
        }

    @Test
    fun `GIVEN a payment being updated WHEN dismissing THEN only the update counts`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

        // When
        viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)

        // Then
        assertTrackedNames(AnalyticsEventNames.PAYMENT_FAILED_UPDATE_CLICKED)
        assertCommands(NavigationCommand.NavigateBackFrom(route))
    }

    @Test
    fun `GIVEN a dismissed notice WHEN dismissing again THEN only the first tap counts`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)

        // When
        viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)

        // Then
        assertTrackedNames(AnalyticsEventNames.PAYMENT_FAILED_NOTICE_DISMISSED)
        assertCommands(NavigationCommand.NavigateBackFrom(route))
    }

    @Test
    fun `GIVEN a dismissed notice WHEN updating the payment THEN only the dismissal counts`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)

            // When
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // Then
            assertTrue(actions.isEmpty())
            assertTrackedNames(AnalyticsEventNames.PAYMENT_FAILED_NOTICE_DISMISSED)
            assertCommands(NavigationCommand.NavigateBackFrom(route))
        }

    @Test
    fun `GIVEN an open notice WHEN the payment goes through THEN closes it and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            status.value = paidStatus

            // Then
            assertCommands(NavigationCommand.Close(route))
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN an open notice WHEN the failed payment ends Pro THEN it stays`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        status.value = endedStatus

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN a notice closed by the payment WHEN tapping it THEN nothing else happens`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        status.value = paidStatus

        // When
        viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)

        // Then
        assertCommands(NavigationCommand.Close(route))
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a restored notice WHEN the store first answers with no failed payment THEN it stays`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(initialStatus = null)

            // When
            status.value = paidStatus

            // Then
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a restored notice WHEN the failed payment is seen THEN it stays`() = runTest(testDispatcher) {
        // Given
        prepareScenario(initialStatus = null)
        status.value = paidStatus

        // When
        status.value = failedStatus

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN a restored notice that saw the failed payment WHEN it is fixed THEN closes the notice`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(initialStatus = null)
            status.value = paidStatus
            status.value = failedStatus

            // When
            status.value = paidStatus

            // Then
            assertCommands(NavigationCommand.Close(route))
        }

    @Test
    fun `GIVEN a restored notice before the store answers WHEN dismissing it THEN closes it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(initialStatus = null)

            // When
            viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)

            // Then
            assertCommands(NavigationCommand.NavigateBackFrom(route))
        }

    @Test
    fun `GIVEN a restored notice before the store answers WHEN updating THEN leads to the subscription at once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(initialStatus = null)

            // When
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // Then
            assertCommands(
                NavigationCommand.NavigateBackFrom(route),
                NavigationCommand.NavigateOrPopTo(SubscriptionDetailsNavRoute),
            )
        }

    @Test
    fun `GIVEN a dismissed notice WHEN the payment goes through THEN closes nothing more`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(PaymentFailedUiEvent.OnDismiss)

        // When
        status.value = paidStatus

        // Then
        assertCommands(NavigationCommand.NavigateBackFrom(route))
    }

    @Test
    fun `GIVEN the subscription page opened by the notice WHEN the payment goes through THEN closes nothing more`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(paymentPageUrl = null)
            viewModel.onEvent(PaymentFailedUiEvent.OnUpdatePaymentClick)

            // When
            status.value = paidStatus

            // Then
            assertCommands(
                NavigationCommand.NavigateBackFrom(route),
                NavigationCommand.NavigateOrPopTo(SubscriptionDetailsNavRoute),
            )
        }

    private fun assertCommands(vararg expected: NavigationCommand) {
        assertEquals(
            expected = expected.toList(),
            actual = commands,
        )
    }

    private fun assertTrackedNames(vararg expected: String) {
        assertEquals(
            expected = expected.toList(),
            actual = trackedEvents.map { (name, _) -> name },
        )
    }

    private fun createUpdateClickedEvent(
        store: String,
        isPro: Boolean,
    ): Pair<String, Map<String, Any>> = AnalyticsEventNames.PAYMENT_FAILED_UPDATE_CLICKED to mapOf(
        AnalyticsParams.SOURCE to "startup",
        AnalyticsParams.STORE to store,
        AnalyticsParams.IS_PRO to isPro,
    )

    private fun createPro(failedPayment: FailedPayment?): SubscriptionStatus = SubscriptionStatus.Pro(
        planType = ProPlanType.MONTHLY,
        productIdentifier = PRODUCT_ID,
        purchaseTimestamp = null,
        expirationTimestamp = null,
        willRenew = true,
        store = PurchaseStore.PLAY_STORE,
        managementUrl = null,
        failedPayment = failedPayment,
    )

    private fun TestScope.prepareScenario(
        initialStatus: SubscriptionStatus? = failedStatus,
        paymentPageUrl: String? = PAYMENT_PAGE_URL,
    ) {
        val navigator = Navigator()
        actions = mutableListOf()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        status = MutableStateFlow(initialStatus)
        backgroundScope.launch { navigator.commands.collect(commands::add) }
        viewModel = PaymentFailedViewModel(
            route = route,
            getSubscriptionStatusFlow = { status },
            getPaymentPageUrl = { paymentPageUrl },
            navigator = navigator,
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        backgroundScope.launch { viewModel.uiAction.collect(actions::add) }
    }

    private companion object {
        const val PRODUCT_ID = "premium-month"
        const val PAYMENT_PAGE_URL = "https://store.example/payment"
    }
}
