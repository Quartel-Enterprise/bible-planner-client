package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.UnsettledFreeStatusHolder
import com.quare.bibleplanner.core.provider.billing.domain.repository.FakeScriptedDesktopBillingRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncDesktopBillingUseCaseTest {
    private val untilExpiration = 30.minutes
    private val requestDuration = 5.seconds
    private val endingPro = SubscriptionStatus.Pro(
        planType = ProPlanType.MONTHLY,
        productIdentifier = "premium-month",
        purchaseTimestamp = null,
        expirationTimestamp = untilExpiration.inWholeMilliseconds,
        willRenew = false,
        store = PurchaseStore.WEB,
        managementUrl = null,
        failedPayment = null,
    )
    private val userId = MutableStateFlow<String?>(null)
    private val appForegroundStateHolder = AppForegroundStateHolder()
    private lateinit var repository: FakeScriptedDesktopBillingRepository
    private lateinit var useCase: SyncDesktopBillingUseCase

    @Test
    fun `GIVEN an authenticated user WHEN syncing THEN reads the subscription once`() = runTest {
        // Given
        prepareScenario(initialUserId = "user-1")

        // When
        backgroundScope.launch { useCase() }
        awaitRequest()

        // Then
        assertEquals(endingPro, repository.subscriptionStatus.value)
        assertEquals(1, repository.refreshTimestamps.size)
    }

    @Test
    fun `GIVEN no authenticated user WHEN syncing THEN asks nothing and has no status`() = runTest {
        // Given
        prepareScenario(initialUserId = null)

        // When
        backgroundScope.launch { useCase() }
        awaitRequest()

        // Then
        assertNull(repository.subscriptionStatus.value)
        assertEquals(emptyList(), repository.refreshTimestamps)
    }

    @Test
    fun `GIVEN a synced user WHEN signing out THEN clears the subscription`() = runTest {
        // Given
        prepareScenario(initialUserId = "user-1")
        backgroundScope.launch { useCase() }
        awaitRequest()

        // When
        userId.value = null
        awaitRequest()

        // Then
        assertNull(repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN a signed-out app WHEN signing in THEN reads the subscription`() = runTest {
        // Given
        prepareScenario(initialUserId = null)
        backgroundScope.launch { useCase() }
        awaitRequest()

        // When
        userId.value = "user-1"
        awaitRequest()

        // Then
        assertEquals(endingPro, repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN a synced user WHEN the subscription ends with the app open THEN turns Free`() = runTest {
        // Given
        prepareScenario(initialUserId = "user-1")
        backgroundScope.launch { useCase() }
        awaitRequest()
        repository.answer = SubscriptionStatus.Free

        // When
        advanceTimeBy(untilExpiration + 1.minutes)
        runCurrent()

        // Then
        assertEquals(SubscriptionStatus.Free, repository.subscriptionStatus.value)
    }

    @Test
    fun `GIVEN a request from coming back to the foreground WHEN signing out before its answer THEN has no status`() =
        runTest {
            // Given
            prepareScenario(initialUserId = "user-1")
            backgroundScope.launch { useCase() }
            awaitRequest()
            appForegroundStateHolder.onBackgrounded()
            runCurrent()
            appForegroundStateHolder.onForegrounded()
            runCurrent()

            // When
            userId.value = null
            awaitRequest()

            // Then
            assertNull(repository.subscriptionStatus.value)
        }

    private fun TestScope.awaitRequest() {
        advanceTimeBy(requestDuration)
        runCurrent()
    }

    private fun TestScope.prepareScenario(initialUserId: String?) {
        val currentTimestampProvider = CurrentTimestampProvider { currentTime }
        userId.value = initialUserId
        appForegroundStateHolder.onForegrounded()
        repository = FakeScriptedDesktopBillingRepository(
            currentTimestampProvider = currentTimestampProvider,
            requestDuration = requestDuration,
            answer = endingPro,
        )
        useCase = SyncDesktopBillingUseCase(
            syncBillingUserId = SyncBillingUserIdUseCase(
                observeSettledUserId = { userId },
                getAppInstanceId = { null },
                getInstallCampaign = { null },
                billingUserAccount = BillingUserAccountDesktop(repository),
            ),
            keepSubscriptionStatusCurrent = KeepSubscriptionStatusCurrentUseCase(
                repository = repository,
                appForegroundStateHolder = appForegroundStateHolder,
                currentTimestampProvider = currentTimestampProvider,
                unsettledFreeStatusHolder = UnsettledFreeStatusHolder(currentTimestampProvider),
            ),
        )
    }
}
