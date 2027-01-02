package com.quare.bibleplanner.feature.paymentfailed.domain.usecase.impl

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.paymentfailed.data.PaymentFailedPreferencesImpl
import com.quare.bibleplanner.feature.paymentfailed.domain.PaymentFailedPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObservePaymentFailedNoticeUseCaseTest {
    private val currentAnswerWait = 5.seconds
    private val deviceTimeZone = UtcOffset(hours = -3).asTimeZone()

    // Already the 16th in UTC, still the 15th on the device
    private val proEndTimestamp = Instant.parse("2027-01-16T01:30:00Z").toEpochMilliseconds()
    private val failedPayment = FailedPayment(
        detectedTimestamp = FIRST_FAILURE,
        proEndTimestamp = proEndTimestamp,
    )
    private val laterFailedPayment = failedPayment.copy(detectedTimestamp = LATER_FAILURE)
    private lateinit var useCase: ObservePaymentFailedNoticeUseCase
    private lateinit var status: MutableStateFlow<SubscriptionStatus?>
    private lateinit var foregroundStateHolder: AppForegroundStateHolder
    private lateinit var preferences: PaymentFailedPreferences
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @Test
    fun `GIVEN a Pro with a failed payment in the foreground WHEN observing THEN opens the notice with its last day`() =
        runTest {
            // Given
            prepareScenario(initialStatus = createPro(failedPayment))

            // When
            startObserving()

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        PaymentFailedNavRoute(
                            isProEnded = false,
                            proEndDate = "2027-01-15",
                            hasPaymentPage = true,
                        ),
                    ),
                ),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN a failure only in the cache WHEN the store answers that it was paid THEN nothing opens`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase() }
        advanceTimeBy(currentAnswerWait - 1.milliseconds)

        // When
        status.value = createPro(failedPayment = null)
        waitForCurrentAnswer()

        // Then
        assertNothingHappened()
    }

    @Test
    fun `GIVEN a Pro ended by the failed payment WHEN observing THEN the notice tells that Pro ended`() = runTest {
        // Given
        prepareScenario(initialStatus = createEnded(failedPayment))

        // When
        startObserving()

        // Then
        assertEquals(
            expected = listOf(true),
            actual = getOpenedRoutes().map(PaymentFailedNavRoute::isProEnded),
        )
    }

    @Test
    fun `GIVEN an unknown end of Pro WHEN observing THEN the notice has no date`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment.copy(proEndTimestamp = null)))

        // When
        startObserving()

        // Then
        assertEquals(
            expected = listOf<String?>(null),
            actual = getOpenedRoutes().map(PaymentFailedNavRoute::proEndDate),
        )
    }

    @Test
    fun `GIVEN no page to change the payment in WHEN observing THEN the notice tells there is none`() = runTest {
        // Given
        prepareScenario(
            initialStatus = createPro(failedPayment),
            paymentPageUrl = null,
        )

        // When
        startObserving()

        // Then
        assertEquals(
            expected = listOf(false),
            actual = getOpenedRoutes().map(PaymentFailedNavRoute::hasPaymentPage),
        )
    }

    @Test
    fun `GIVEN a Pro with a failed payment WHEN the notice opens THEN tracks the warning with its store`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment))

        // When
        startObserving()

        // Then
        assertEquals(
            expected = listOf(
                createWarningShownEvent(
                    store = "play_store",
                    isPro = true,
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a Pro ended by the failed payment WHEN the notice opens THEN tracks the warning as not Pro`() = runTest {
        // Given
        prepareScenario(initialStatus = createEnded(failedPayment))

        // When
        startObserving()

        // Then
        assertEquals(
            expected = listOf(
                createWarningShownEvent(
                    store = "app_store",
                    isPro = false,
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the app in the background WHEN a payment fails THEN does nothing and saves nothing`() = runTest {
        // Given
        prepareScenario(
            initialStatus = createPro(failedPayment = null),
            isForeground = false,
        )
        startObserving()

        // When
        status.value = createPro(failedPayment)
        waitForCurrentAnswer()

        // Then
        assertNothingHappened()
    }

    @Test
    fun `GIVEN a payment that failed in the background WHEN the app comes back THEN opens the notice`() = runTest {
        // Given
        prepareScenario(
            initialStatus = createPro(failedPayment),
            isForeground = false,
        )
        startObserving()

        // When
        foregroundStateHolder.onForegrounded()
        waitForCurrentAnswer()

        // Then
        assertOpenedTimes(1)
    }

    @Test
    fun `GIVEN a payment that failed and was fixed in the background WHEN the app comes back THEN opens nothing`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = createPro(failedPayment),
                isForeground = false,
            )
            startObserving()
            status.value = createPro(failedPayment = null)
            waitForCurrentAnswer()

            // When
            foregroundStateHolder.onForegrounded()
            waitForCurrentAnswer()

            // Then
            assertNothingHappened()
        }

    @Test
    fun `GIVEN a notice already opened WHEN the app leaves and comes back THEN does not open it again`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment))
        startObserving()

        // When
        foregroundStateHolder.onBackgrounded()
        foregroundStateHolder.onForegrounded()
        waitForCurrentAnswer()

        // Then
        assertOpenedTimes(1)
    }

    @Test
    fun `GIVEN a notice already opened WHEN the same failure is reported again THEN does not open it again`() =
        runTest {
            // Given
            prepareScenario(initialStatus = createPro(failedPayment))
            startObserving()

            // When
            status.value = createPro(failedPayment.copy(proEndTimestamp = null))
            waitForCurrentAnswer()

            // Then
            assertOpenedTimes(1)
        }

    @Test
    fun `GIVEN a notice already opened WHEN the same failure ends Pro THEN does not open it again`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment))
        startObserving()

        // When
        status.value = createEnded(failedPayment)
        waitForCurrentAnswer()

        // Then
        assertOpenedTimes(1)
    }

    @Test
    fun `GIVEN a failure noticed in a previous launch WHEN observing THEN opens and tracks nothing`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment))
        preferences.setNoticedFailureTimestamp(FIRST_FAILURE)

        // When
        startObserving()

        // Then
        assertOpenedTimes(0)
    }

    @Test
    fun `GIVEN a notice opened WHEN observing THEN saves the failure for the next launches`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment))

        // When
        startObserving()

        // Then
        assertEquals(
            expected = FIRST_FAILURE,
            actual = preferences.getNoticedFailureTimestamp(),
        )
    }

    @Test
    fun `GIVEN a noticed failure that was fixed WHEN a later renewal fails THEN opens the notice again`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment))
        startObserving()
        status.value = createPro(failedPayment = null)
        waitForCurrentAnswer()

        // When
        status.value = createPro(laterFailedPayment)
        waitForCurrentAnswer()

        // Then
        assertOpenedTimes(2)
    }

    @Test
    fun `GIVEN a failure noticed in a previous launch WHEN a later one is observed THEN opens the notice`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(laterFailedPayment))
        preferences.setNoticedFailureTimestamp(FIRST_FAILURE)

        // When
        startObserving()

        // Then
        assertOpenedTimes(1)
    }

    @Test
    fun `GIVEN the Windows app WHEN observing a failed payment THEN does nothing and saves nothing`() = runTest {
        // Given
        prepareScenario(
            initialStatus = createPro(failedPayment),
            platform = Platform.Desktop.Windows,
        )

        // When
        startObserving()

        // Then
        assertNothingHappened()
    }

    @Test
    fun `GIVEN the Mac app WHEN observing a failed payment THEN opens the notice`() = runTest {
        // Given
        prepareScenario(
            initialStatus = createPro(failedPayment),
            platform = Platform.Desktop.MacOs,
        )

        // When
        startObserving()

        // Then
        assertOpenedTimes(1)
    }

    @Test
    fun `GIVEN a status that did not load WHEN observing THEN does nothing and saves nothing`() = runTest {
        // Given
        prepareScenario(initialStatus = null)

        // When
        startObserving()

        // Then
        assertNothingHappened()
    }

    @Test
    fun `GIVEN a status that did not load WHEN it loads with a failed payment THEN opens the notice`() = runTest {
        // Given
        prepareScenario(initialStatus = null)
        startObserving()

        // When
        status.value = createPro(failedPayment)
        waitForCurrentAnswer()

        // Then
        assertOpenedTimes(1)
    }

    @Test
    fun `GIVEN a Pro with its payment up to date WHEN observing THEN does nothing and saves nothing`() = runTest {
        // Given
        prepareScenario(initialStatus = createPro(failedPayment = null))

        // When
        startObserving()

        // Then
        assertNothingHappened()
    }

    @Test
    fun `GIVEN a free user WHEN observing THEN does nothing and saves nothing`() = runTest {
        // Given
        prepareScenario(initialStatus = SubscriptionStatus.Free)

        // When
        startObserving()

        // Then
        assertNothingHappened()
    }

    private fun TestScope.startObserving() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase() }
        waitForCurrentAnswer()
    }

    private fun getOpenedRoutes(): List<PaymentFailedNavRoute> = commands.map { command ->
        (command as NavigationCommand.Navigate).route as PaymentFailedNavRoute
    }

    // Why: the notice waits for the store's own answer, after the cached one.
    private fun TestScope.waitForCurrentAnswer() {
        advanceTimeBy(currentAnswerWait)
        runCurrent()
    }

    // Each opening is tracked once, and nothing is tracked without one
    private fun assertOpenedTimes(times: Int) {
        assertEquals(
            expected = times,
            actual = getOpenedRoutes().size,
        )
        assertEquals(
            expected = List(times) { AnalyticsEventNames.PAYMENT_FAILED_WARNING_SHOWN },
            actual = trackedEvents.map { (name, _) -> name },
        )
    }

    private suspend fun assertNothingHappened() {
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.isEmpty())
        assertNull(preferences.getNoticedFailureTimestamp())
    }

    private fun createWarningShownEvent(
        store: String,
        isPro: Boolean,
    ): Pair<String, Map<String, Any>> = AnalyticsEventNames.PAYMENT_FAILED_WARNING_SHOWN to mapOf(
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

    private fun createEnded(failedPayment: FailedPayment): SubscriptionStatus = SubscriptionStatus.EndedByFailedPayment(
        productIdentifier = PRODUCT_ID,
        store = PurchaseStore.APP_STORE,
        managementUrl = null,
        failedPayment = failedPayment,
    )

    private fun TestScope.prepareScenario(
        initialStatus: SubscriptionStatus?,
        isForeground: Boolean = true,
        paymentPageUrl: String? = PAYMENT_PAGE_URL,
        platform: Platform = Platform.Android,
    ) {
        val navigator = Navigator()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        status = MutableStateFlow(initialStatus)
        preferences = PaymentFailedPreferencesImpl(FakePreferencesDataStore(emptyPreferences()))
        foregroundStateHolder = AppForegroundStateHolder()
        if (isForeground) foregroundStateHolder.onForegrounded()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.collect(commands::add) }
        useCase = ObservePaymentFailedNoticeUseCase(
            getSubscriptionStatusFlow = { status },
            getPaymentPageUrl = { paymentPageUrl },
            appForegroundStateHolder = foregroundStateHolder,
            paymentFailedPreferences = preferences,
            localDateTimeProvider = { timestamp ->
                Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(deviceTimeZone)
            },
            platform = platform,
            navigator = navigator,
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    private companion object {
        const val PRODUCT_ID = "premium-month"
        const val PAYMENT_PAGE_URL = "https://store.example/payment"
        const val FIRST_FAILURE = 1_800_000_000_000L
        const val LATER_FAILURE = 1_810_000_000_000L
    }
}
