package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.UnsettledFreeStatusHolder
import com.quare.bibleplanner.core.provider.billing.domain.repository.FakeScriptedDesktopBillingRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class KeepSubscriptionStatusCurrentUseCaseTest {
    private val startTimestamp = 1_800_000_000_000L
    private val untilExpiration = 30.minutes + 30.seconds
    private val checkInterval = 1.minutes
    private val renewalMargin = 10.minutes
    private val retryInterval = 15.minutes
    private val failedPaymentInterval = 5.minutes
    private val failedPayment = FailedPayment(
        detectedTimestamp = startTimestamp,
        proEndTimestamp = null,
    )
    private val ended = SubscriptionStatus.EndedByFailedPayment(
        productIdentifier = "premium-month",
        store = PurchaseStore.WEB,
        managementUrl = null,
        failedPayment = failedPayment,
    )
    private lateinit var repository: FakeScriptedDesktopBillingRepository
    private lateinit var appForegroundStateHolder: AppForegroundStateHolder
    private lateinit var unsettledFreeStatusHolder: UnsettledFreeStatusHolder
    private var sleptDuration = Duration.ZERO

    @Test
    fun `GIVEN a subscription that will not renew WHEN a minute passes after its expiration THEN turns Free`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = false),
                answer = SubscriptionStatus.Free,
            )

            // When
            advance(untilExpiration + checkInterval)

            // Then
            assertEquals(SubscriptionStatus.Free, repository.subscriptionStatus.value)
            assertEquals(1, repository.refreshTimestamps.size)
        }

    @Test
    fun `GIVEN a subscription that will not renew WHEN it has not expired yet THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = false),
            answer = SubscriptionStatus.Free,
        )

        // When
        advance(untilExpiration - 1.milliseconds)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a subscription that renews WHEN less than ten minutes pass after its expiration THEN asks nothing`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = true),
                answer = SubscriptionStatus.Free,
            )

            // When
            advance(untilExpiration + renewalMargin - 1.milliseconds)

            // Then
            assertEquals(emptyList(), repository.refreshTimestamps)
        }

    @Test
    fun `GIVEN a subscription that renews WHEN its ten minutes of margin pass THEN asks once within a minute`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = true),
                answer = SubscriptionStatus.Free,
            )

            // When
            advance(untilExpiration + renewalMargin + checkInterval)

            // Then
            assertEquals(SubscriptionStatus.Free, repository.subscriptionStatus.value)
            assertEquals(1, repository.refreshTimestamps.size)
        }

    @Test
    fun `GIVEN a renewal with a new expiration WHEN the new date has not passed its margin THEN asks nothing`() =
        runTest {
            // Given
            val renewedUntilExpiration = 2.hours + 30.seconds
            prepareScenario(
                status = pro(willRenew = true),
                answer = pro(
                    willRenew = true,
                    untilExpiration = renewedUntilExpiration,
                ),
            )
            advance(untilExpiration + renewalMargin + checkInterval)
            repository.refreshTimestamps.clear()

            // When
            advanceUntil(renewedUntilExpiration + renewalMargin - 1.milliseconds)

            // Then
            assertEquals(emptyList(), repository.refreshTimestamps)
        }

    @Test
    fun `GIVEN a renewal with a new expiration WHEN the new date passes its margin THEN asks again`() = runTest {
        // Given
        val renewedUntilExpiration = 2.hours + 30.seconds
        prepareScenario(
            status = pro(willRenew = true),
            answer = pro(
                willRenew = true,
                untilExpiration = renewedUntilExpiration,
            ),
        )
        advance(untilExpiration + renewalMargin + checkInterval)
        repository.refreshTimestamps.clear()
        repository.answer = SubscriptionStatus.Free

        // When
        advanceUntil(renewedUntilExpiration + renewalMargin + checkInterval)

        // Then
        assertEquals(1, repository.refreshTimestamps.size)
        assertEquals(SubscriptionStatus.Free, repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN an ended subscription and no connection WHEN an hour passes THEN asks every fifteen minutes`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = false),
            )

            // When
            advance(untilExpiration + checkInterval + 1.hours)

            // Then
            assertAskedEveryRetryIntervalForAnHour()
        }

    @Test
    fun `GIVEN a failed card in its grace period WHEN an hour passes THEN asks every fifteen minutes`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = true),
            answer = pro(willRenew = true),
        )

        // When
        advance(untilExpiration + renewalMargin + checkInterval + 1.hours)

        // Then
        assertAskedEveryRetryIntervalForAnHour()
    }

    @Test
    fun `GIVEN a grace period whose renewal is then canceled WHEN an hour passes THEN asks every fifteen minutes`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = true),
                answer = pro(willRenew = false),
            )

            // When
            advance(untilExpiration + renewalMargin + checkInterval + 1.hours)

            // Then
            assertAskedEveryRetryIntervalForAnHour()
        }

    @Test
    fun `GIVEN a lifetime Pro WHEN a day passes THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            status = pro(
                willRenew = true,
                untilExpiration = null,
            ),
        )

        // When
        advance(1.days)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a Free status WHEN a day passes THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            status = SubscriptionStatus.Free,
        )

        // When
        advance(1.days)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN no status yet WHEN a day passes THEN asks nothing`() = runTest {
        // Given
        prepareScenario(status = null)

        // When
        advance(1.days)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a sign-out after the expiration WHEN more time passes THEN stops asking`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = false),
        )
        advance(untilExpiration + checkInterval)
        repository.refreshTimestamps.clear()
        repository.clearSubscriptionStatus()

        // When
        advance(1.hours)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN an app in the background WHEN the subscription ends THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = false),
            answer = SubscriptionStatus.Free,
        )
        appForegroundStateHolder.onBackgrounded()

        // When
        advance(untilExpiration + 1.hours)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a subscription still Pro after it ended WHEN the app goes to the background THEN stops asking`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = false),
            )
            advance(untilExpiration + checkInterval)
            repository.refreshTimestamps.clear()

            // When
            appForegroundStateHolder.onBackgrounded()
            advance(1.hours)

            // Then
            assertEquals(emptyList(), repository.refreshTimestamps)
        }

    @Test
    fun `GIVEN a computer that slept past the expiration WHEN a minute passes awake THEN turns Free`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = false),
            answer = SubscriptionStatus.Free,
        )
        advance(5.minutes)
        sleptDuration = 8.hours

        // When
        advance(checkInterval)

        // Then
        assertEquals(SubscriptionStatus.Free, repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN an active subscription WHEN the app comes back to the foreground THEN asks once at once`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = false),
            answer = pro(willRenew = false),
        )
        appForegroundStateHolder.onBackgrounded()
        advance(5.minutes)

        // When
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(listOf(now()), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a Free status WHEN the app comes back to the foreground THEN picks up a purchase at once`() = runTest {
        // Given
        prepareScenario(
            status = SubscriptionStatus.Free,
            answer = pro(willRenew = true),
        )
        appForegroundStateHolder.onBackgrounded()
        advance(5.minutes)

        // When
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(listOf(now()), repository.refreshTimestamps)
        assertEquals(pro(willRenew = true), repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN a lifetime Pro WHEN the app comes back to the foreground THEN asks once at once`() = runTest {
        // Given
        prepareScenario(
            status = pro(
                willRenew = true,
                untilExpiration = null,
            ),
        )
        appForegroundStateHolder.onBackgrounded()
        advance(5.minutes)

        // When
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(listOf(now()), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN no status yet WHEN the app comes back to the foreground THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            status = null,
            answer = SubscriptionStatus.Free,
        )
        appForegroundStateHolder.onBackgrounded()
        advance(5.minutes)

        // When
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a subscription ended meanwhile WHEN the app comes back to the foreground THEN turns Free at once`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = false),
                answer = SubscriptionStatus.Free,
            )
            appForegroundStateHolder.onBackgrounded()
            advance(untilExpiration + 1.minutes)

            // When
            appForegroundStateHolder.onForegrounded()
            runCurrent()

            // Then
            assertEquals(listOf(now()), repository.refreshTimestamps)
            assertEquals(SubscriptionStatus.Free, repository.subscriptionStatus.value)
        }

    @Test
    fun `GIVEN a renewal due for less than ten minutes WHEN the app comes back to the foreground THEN asks nothing`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = true),
                answer = SubscriptionStatus.Free,
            )
            appForegroundStateHolder.onBackgrounded()
            advance(untilExpiration + 5.minutes)

            // When
            appForegroundStateHolder.onForegrounded()
            runCurrent()

            // Then
            assertEquals(emptyList(), repository.refreshTimestamps)
        }

    @Test
    fun `GIVEN a renewal due for more than ten minutes WHEN the app comes back to the foreground THEN asks at once`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = true),
                answer = SubscriptionStatus.Free,
            )
            appForegroundStateHolder.onBackgrounded()
            advance(untilExpiration + renewalMargin)

            // When
            appForegroundStateHolder.onForegrounded()
            runCurrent()

            // Then
            assertEquals(listOf(now()), repository.refreshTimestamps)
        }

    @Test
    fun `GIVEN an ended Pro and no connection WHEN the app comes back to the foreground THEN asks only once`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = false),
            )
            appForegroundStateHolder.onBackgrounded()
            advance(untilExpiration + 1.minutes)

            // When
            appForegroundStateHolder.onForegrounded()
            runCurrent()

            // Then
            assertEquals(listOf(now()), repository.refreshTimestamps)
        }

    @Test
    fun `GIVEN a return during the renewal margin WHEN the margin passes THEN asks within a minute`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = true),
            answer = SubscriptionStatus.Free,
        )
        appForegroundStateHolder.onBackgrounded()
        advance(untilExpiration + 5.minutes)
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // When
        advance(5.minutes + checkInterval)

        // Then
        assertEquals(1, repository.refreshTimestamps.size)
        assertEquals(SubscriptionStatus.Free, repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN a return during the renewal margin WHEN another account signs in THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = true),
            answer = SubscriptionStatus.Free,
        )
        appForegroundStateHolder.onBackgrounded()
        advance(untilExpiration + 5.minutes)
        appForegroundStateHolder.onForegrounded()
        runCurrent()
        repository.clearSubscriptionStatus()
        runCurrent()

        // When
        repository.subscriptionStatus.value = pro(
            willRenew = false,
            untilExpiration = untilExpiration + 30.days,
        )
        runCurrent()

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a status that arrives already ended WHEN less than fifteen minutes pass THEN asks nothing`() = runTest {
        // Given
        prepareScenario(
            status = pro(
                willRenew = false,
                untilExpiration = -checkInterval,
            ),
        )

        // When
        advance(retryInterval - 1.milliseconds)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a renewal later than its margin WHEN it reaches the store THEN turns Pro again by itself`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = true),
            answer = SubscriptionStatus.Free,
        )
        advance(untilExpiration + renewalMargin + checkInterval)
        val renewedPro = pro(
            willRenew = true,
            untilExpiration = untilExpiration + 30.days,
        )
        repository.answer = renewedPro

        // When
        advance(retryInterval + checkInterval)

        // Then
        assertEquals(renewedPro, repository.subscriptionStatus.value)
        assertEquals(2, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN a late renewal and a sign-out WHEN a Free account signs in THEN stops asking`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = true),
            answer = SubscriptionStatus.Free,
        )
        advance(untilExpiration + renewalMargin + checkInterval)
        repository.clearSubscriptionStatus()
        runCurrent()

        // When
        repository.subscriptionStatus.value = SubscriptionStatus.Free
        advance(1.hours)

        // Then
        assertEquals(1, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN a late renewal and a trip to the background WHEN it reaches the store THEN turns Pro by itself`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = true),
                answer = SubscriptionStatus.Free,
            )
            advance(untilExpiration + renewalMargin + checkInterval)
            appForegroundStateHolder.onBackgrounded()
            advance(checkInterval)
            appForegroundStateHolder.onForegrounded()
            runCurrent()
            val renewedPro = pro(
                willRenew = true,
                untilExpiration = untilExpiration + 30.days,
            )
            repository.answer = renewedPro

            // When
            advance(retryInterval + checkInterval)

            // Then
            assertEquals(renewedPro, repository.subscriptionStatus.value)
        }

    @Test
    fun `GIVEN a late renewal WHEN another Free account signs in in the background THEN asks only on the return`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = true),
                answer = SubscriptionStatus.Free,
            )
            advance(untilExpiration + renewalMargin + checkInterval)
            appForegroundStateHolder.onBackgrounded()
            runCurrent()
            repository.clearSubscriptionStatus()
            runCurrent()
            repository.subscriptionStatus.value = SubscriptionStatus.Free
            runCurrent()

            // When
            appForegroundStateHolder.onForegrounded()
            advance(1.hours)

            // Then
            assertEquals(2, repository.refreshTimestamps.size)
        }

    @Test
    fun `GIVEN a renewal that never comes WHEN a day passes after the expiration THEN stops asking`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = true),
            answer = SubscriptionStatus.Free,
        )
        advance(untilExpiration + 1.days)
        val refreshCount = repository.refreshTimestamps.size

        // When
        advance(1.days)

        // Then
        assertEquals(refreshCount, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN a return to the foreground WHEN another follows within a minute THEN asks only once`() = runTest {
        // Given
        prepareScenario(status = pro(willRenew = true))
        appForegroundStateHolder.onBackgrounded()
        runCurrent()
        appForegroundStateHolder.onForegrounded()
        advance(30.seconds)

        // When
        appForegroundStateHolder.onBackgrounded()
        runCurrent()
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(1, repository.refreshTimestamps.size)
    }

    private fun assertAskedEveryRetryIntervalForAnHour() {
        val gaps = repository.refreshTimestamps.zipWithNext { previous, next -> (next - previous).milliseconds }
        assertEquals(List(4) { retryInterval }, gaps)
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    @Test
    fun `GIVEN a free person WHEN they come back to the window THEN asks about the subscription once`() = runTest {
        // Given
        prepareScenario(
            status = SubscriptionStatus.Free,
            answer = pro(willRenew = true),
        )

        // When
        appForegroundStateHolder.onReturned()
        runCurrent()

        // Then
        assertEquals(1, repository.refreshTimestamps.size)
        assertEquals(pro(willRenew = true), repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN a person who just came back WHEN they come back again within a minute THEN asks nothing more`() =
        runTest {
            // Given
            prepareScenario(
                status = SubscriptionStatus.Free,
                answer = SubscriptionStatus.Free,
            )
            appForegroundStateHolder.onReturned()
            advance(30.seconds)

            // When
            appForegroundStateHolder.onReturned()
            runCurrent()

            // Then
            assertEquals(1, repository.refreshTimestamps.size)
        }

    @Test
    fun `GIVEN a request still on its way WHEN the person comes back again THEN still gets its answer`() = runTest {
        // Given
        prepareScenario(
            status = SubscriptionStatus.Free,
            answer = pro(willRenew = true),
            requestDuration = 5.seconds,
        )
        appForegroundStateHolder.onReturned()
        advance(1.seconds)

        // When
        appForegroundStateHolder.onReturned()
        advance(5.seconds)

        // Then
        assertEquals(pro(willRenew = true), repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN a checkout open in the browser WHEN it is paid after the paywall closed THEN turns Pro by itself`() =
        runTest {
            // Given
            prepareScenario(
                status = SubscriptionStatus.Free,
                answer = SubscriptionStatus.Free,
            )
            unsettledFreeStatusHolder.onCheckoutOpened()
            appForegroundStateHolder.onReturned()
            advance(20.minutes)

            // When
            repository.answer = pro(willRenew = true)
            advance(checkInterval)

            // Then
            assertEquals(pro(willRenew = true), repository.subscriptionStatus.value)
        }

    @Test
    fun `GIVEN a checkout nobody paid WHEN an hour passes THEN stops asking`() = runTest {
        // Given
        prepareScenario(
            status = SubscriptionStatus.Free,
            answer = SubscriptionStatus.Free,
        )
        unsettledFreeStatusHolder.onCheckoutOpened()
        appForegroundStateHolder.onReturned()
        advance(1.hours + checkInterval)
        val refreshes = repository.refreshTimestamps.size

        // When
        advance(1.days)

        // Then
        assertEquals(refreshes, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN a first read that failed WHEN a minute passes THEN asks again until there is an answer`() = runTest {
        // Given
        prepareScenario(
            status = null,
            answer = pro(
                willRenew = true,
                untilExpiration = null,
            ),
        )
        unsettledFreeStatusHolder.onUnanswered()
        repository.subscriptionStatus.value = SubscriptionStatus.Free
        runCurrent()

        // When
        advance(checkInterval)

        // Then
        assertEquals(1, repository.refreshTimestamps.size)
        assertEquals(
            expected = pro(
                willRenew = true,
                untilExpiration = null,
            ),
            actual = repository.subscriptionStatus.value,
        )
    }

    @Test
    fun `GIVEN a read that keeps failing WHEN an hour passes THEN asks less and less often`() = runTest {
        // Given
        prepareScenario(
            status = null,
            answer = SubscriptionStatus.Free,
        )
        repeat(5) { unsettledFreeStatusHolder.onUnanswered() }
        repository.subscriptionStatus.value = SubscriptionStatus.Free
        runCurrent()

        // When
        advance(1.hours)

        // Then
        assertEquals(4, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN a paywall that is asking by itself WHEN its checkout is open THEN asks nothing more`() = runTest {
        // Given
        prepareScenario(
            status = SubscriptionStatus.Free,
            answer = SubscriptionStatus.Free,
        )
        appForegroundStateHolder.onReturned()
        unsettledFreeStatusHolder.onCheckoutOpened()
        appForegroundStateHolder.onReturned()
        runCurrent()
        val refreshes = repository.refreshTimestamps.size

        // When
        repeat(10) {
            advance(30.seconds)
            unsettledFreeStatusHolder.onAsked()
        }

        // Then
        assertEquals(refreshes, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN an ended subscription WHEN the person keeps switching windows THEN the next retry is not put off`() =
        runTest {
            // Given
            prepareScenario(
                status = pro(willRenew = true),
                answer = null,
            )
            advance(untilExpiration + 1.minutes)

            // When
            repeat(30) {
                appForegroundStateHolder.onReturned()
                advance(checkInterval)
            }

            // Then
            assertTrue(repository.refreshTimestamps.isNotEmpty())
        }

    @Test
    fun `GIVEN a failed payment with the expiration ahead WHEN time passes THEN asks every five minutes`() = runTest {
        // Given
        val failedPro = pro(
            willRenew = true,
            untilExpiration = 1.days,
            failedPayment = failedPayment,
        )
        prepareScenario(
            status = failedPro,
            answer = failedPro,
        )

        // When
        advance(failedPaymentInterval * 3)

        // Then
        assertAskedEveryFailedPaymentInterval()
    }

    @Test
    fun `GIVEN a failed payment without an expiration WHEN time passes THEN asks every five minutes`() = runTest {
        // Given
        val failedPro = pro(
            willRenew = true,
            untilExpiration = null,
            failedPayment = failedPayment,
        )
        prepareScenario(
            status = failedPro,
            answer = failedPro,
        )

        // When
        advance(failedPaymentInterval * 3)

        // Then
        assertAskedEveryFailedPaymentInterval()
    }

    @Test
    fun `GIVEN a subscription ended by a failed payment WHEN time passes THEN asks every fifteen minutes`() = runTest {
        // Given
        prepareScenario(
            status = ended,
            answer = ended,
        )

        // When
        advance(45.minutes)

        // Then
        assertEquals(
            expected = List(3) { index -> startTimestamp + (15.minutes * (index + 1)).inWholeMilliseconds },
            actual = repository.refreshTimestamps,
        )
    }

    @Test
    fun `GIVEN a failed payment WHEN less than five minutes pass THEN asks nothing`() = runTest {
        // Given
        prepareScenario(status = ended)

        // When
        advance(failedPaymentInterval - 1.milliseconds)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a failed payment in the background WHEN an hour passes THEN asks nothing`() = runTest {
        // Given
        prepareScenario(status = ended)
        appForegroundStateHolder.onBackgrounded()

        // When
        advance(1.hours)

        // Then
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a failed payment WHEN the person comes back to the window THEN asks at once`() = runTest {
        // Given
        prepareScenario(
            status = ended,
            answer = ended,
        )
        advance(2.minutes)

        // When
        appForegroundStateHolder.onReturned()
        runCurrent()

        // Then
        assertEquals(listOf(now()), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a renewal that just failed WHEN the app comes back to the foreground THEN asks at once`() = runTest {
        // Given
        val failedPro = pro(
            willRenew = true,
            untilExpiration = 1.minutes,
            failedPayment = failedPayment,
        )
        prepareScenario(
            status = failedPro,
            answer = failedPro,
        )
        appForegroundStateHolder.onBackgrounded()
        advance(2.minutes)

        // When
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(listOf(now()), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a failed payment that goes through WHEN more time passes THEN turns Pro and stops asking`() = runTest {
        // Given
        val paidPro = pro(
            willRenew = true,
            untilExpiration = 30.days,
        )
        prepareScenario(
            status = ended,
            answer = paidPro,
        )

        // When
        advance(1.hours)

        // Then
        assertEquals(paidPro, repository.subscriptionStatus.value)
        assertEquals(1, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN a late renewal ended by a failed payment WHEN it turns Free THEN is still asked about`() = runTest {
        // Given
        prepareScenario(
            status = pro(willRenew = true),
            answer = ended,
        )
        advance(untilExpiration + renewalMargin + checkInterval)
        repository.answer = SubscriptionStatus.Free
        advance(failedPaymentInterval)
        repository.refreshTimestamps.clear()

        // When
        advance(retryInterval)

        // Then
        assertEquals(SubscriptionStatus.Free, repository.subscriptionStatus.value)
        assertEquals(1, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN a checkout opened after Pro ended by a failed payment WHEN it is paid THEN turns Pro in a minute`() =
        runTest {
            // Given
            prepareScenario(
                status = ended,
                answer = ended,
            )
            unsettledFreeStatusHolder.onCheckoutOpened()
            appForegroundStateHolder.onReturned()
            runCurrent()
            repository.answer = pro(willRenew = true)

            // When
            advance(checkInterval)

            // Then
            assertEquals(pro(willRenew = true), repository.subscriptionStatus.value)
        }

    private fun assertAskedEveryFailedPaymentInterval() {
        assertEquals(
            expected = List(3) { index -> startTimestamp + (failedPaymentInterval * (index + 1)).inWholeMilliseconds },
            actual = repository.refreshTimestamps,
        )
    }

    private fun TestScope.advanceUntil(elapsed: Duration) {
        advance(elapsed - currentTime.milliseconds)
    }

    private fun TestScope.now(): Long = startTimestamp + sleptDuration.inWholeMilliseconds + currentTime

    private fun pro(
        willRenew: Boolean,
        untilExpiration: Duration? = this.untilExpiration,
        failedPayment: FailedPayment? = null,
    ): SubscriptionStatus.Pro = SubscriptionStatus.Pro(
        planType = ProPlanType.MONTHLY,
        productIdentifier = "premium-month",
        purchaseTimestamp = startTimestamp,
        expirationTimestamp = untilExpiration?.let { duration -> startTimestamp + duration.inWholeMilliseconds },
        willRenew = willRenew,
        store = PurchaseStore.WEB,
        managementUrl = null,
        failedPayment = failedPayment,
    )

    // Why: the status arrives with the app already open, as after a sign-in, so nothing was asked before the When.
    private fun TestScope.prepareScenario(
        status: SubscriptionStatus?,
        answer: SubscriptionStatus? = null,
        requestDuration: Duration = Duration.ZERO,
    ) {
        val currentTimestampProvider = CurrentTimestampProvider { now() }
        repository = FakeScriptedDesktopBillingRepository(
            currentTimestampProvider = currentTimestampProvider,
            requestDuration = requestDuration,
            answer = answer,
        )
        appForegroundStateHolder = AppForegroundStateHolder().apply { onForegrounded() }
        unsettledFreeStatusHolder = UnsettledFreeStatusHolder(currentTimestampProvider)
        val useCase = KeepSubscriptionStatusCurrentUseCase(
            repository = repository,
            appForegroundStateHolder = appForegroundStateHolder,
            currentTimestampProvider = currentTimestampProvider,
            unsettledFreeStatusHolder = unsettledFreeStatusHolder,
        )
        backgroundScope.launch { useCase() }
        runCurrent()
        repository.subscriptionStatus.value = status
        runCurrent()
    }
}
