package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.repository.FakePendingPlanChangeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ObservePendingPlanChangeUseCaseTest {
    private val effectiveTimestamp = 1_800_007_200_000L
    private val laterExpirationTimestamp = 1_802_685_600_000L

    private lateinit var useCase: ObservePendingPlanChangeUseCase
    private lateinit var subscriptionStatus: MutableStateFlow<SubscriptionStatus?>
    private lateinit var repository: FakePendingPlanChangeRepository

    @Test
    fun `GIVEN a kept change on a subscription renewing on its date WHEN observing THEN emits the change`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = monthlyPro(),
        )

        // When
        val pending = useCase().first()

        // Then
        assertEquals(
            expected = keptChange(),
            actual = pending,
        )
    }

    @Test
    fun `GIVEN a subscription without a renewal instant WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = monthlyPro().copy(expirationTimestamp = null),
        )

        // When
        val pending = useCase().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN no kept change WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = null,
            status = monthlyPro(),
        )

        // When
        val pending = useCase().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the store applied the change WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = monthlyPro().copy(
                planType = ProPlanType.ANNUAL,
                productIdentifier = ANNUAL_PRODUCT,
            ),
        )

        // When
        val pending = useCase().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the subscriber canceled the subscription WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = monthlyPro().copy(willRenew = false),
        )

        // When
        val pending = useCase().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the subscription renewed to a later expiration WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = monthlyPro().copy(expirationTimestamp = laterExpirationTimestamp),
        )

        // When
        val pending = useCase().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the plan changed to another product elsewhere WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = monthlyPro().copy(productIdentifier = OTHER_MONTHLY_PRODUCT),
        )

        // When
        val pending = useCase().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN a free user with a kept change WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = SubscriptionStatus.Free,
        )

        // When
        val pending = useCase().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the subscription is unknown yet WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = null,
        )

        // When
        val pending = useCase().first()

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN a kept change shown WHEN the store applies it THEN emits null`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = monthlyPro(),
        )
        val emissions = mutableListOf<PendingPlanChange?>()
        backgroundScope.launch { useCase().collect(emissions::add) }
        runCurrent()

        // When
        subscriptionStatus.value = monthlyPro().copy(
            planType = ProPlanType.ANNUAL,
            productIdentifier = ANNUAL_PRODUCT,
        )
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(keptChange(), null),
            actual = emissions,
        )
    }

    @Test
    fun `GIVEN a kept change that no longer holds WHEN observing THEN drops it for good`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = SubscriptionStatus.Free,
        )

        // When
        useCase().first()

        // Then
        assertNull(repository.pendingPlanChange.value)
    }

    @Test
    fun `GIVEN the subscription is unknown yet WHEN observing THEN keeps the change for later`() = runTest {
        // Given
        prepareScenario(
            keptChange = keptChange(),
            status = null,
        )

        // When
        useCase().first()

        // Then
        assertEquals(
            expected = keptChange(),
            actual = repository.pendingPlanChange.value,
        )
    }

    private fun monthlyPro(): SubscriptionStatus.Pro = SubscriptionStatus.Pro(
        planType = ProPlanType.MONTHLY,
        productIdentifier = MONTHLY_PRODUCT,
        purchaseTimestamp = null,
        expirationTimestamp = effectiveTimestamp,
        willRenew = true,
        store = PurchaseStore.APP_STORE,
        managementUrl = null,
        failedPayment = null,
    )

    private fun keptChange(): PendingPlanChange = PendingPlanChange(
        targetPlan = ProPlanType.ANNUAL,
        fromProductIdentifier = MONTHLY_PRODUCT,
        effectiveTimestamp = effectiveTimestamp,
    )

    private fun prepareScenario(
        keptChange: PendingPlanChange?,
        status: SubscriptionStatus?,
    ) {
        subscriptionStatus = MutableStateFlow(status)
        repository = FakePendingPlanChangeRepository(initial = keptChange)
        useCase = ObservePendingPlanChangeUseCase(
            pendingPlanChangeRepository = repository,
            getSubscriptionStatusFlow = { subscriptionStatus },
        )
    }

    private companion object {
        const val MONTHLY_PRODUCT = "com.quare.bibleplanner.premium.monthly"
        const val OTHER_MONTHLY_PRODUCT = "com.quare.bibleplanner.premium.monthly.legacy"
        const val ANNUAL_PRODUCT = "com.quare.bibleplanner.premium.annual"
    }
}
