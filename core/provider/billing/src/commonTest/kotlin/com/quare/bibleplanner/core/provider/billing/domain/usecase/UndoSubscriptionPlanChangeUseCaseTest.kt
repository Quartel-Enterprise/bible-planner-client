package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.core.provider.billing.domain.repository.FakePendingPlanChangeRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class UndoSubscriptionPlanChangeUseCaseTest {
    private val expirationTimestamp = 1_800_007_200_000L
    private val monthlyPackage = planPackage(type = StorePackageType.MONTHLY)
    private val annualPackage = planPackage(type = StorePackageType.ANNUAL)

    private lateinit var useCase: UndoSubscriptionPlanChangeUseCase
    private lateinit var pendingPlanChangeRepository: FakePendingPlanChangeRepository
    private lateinit var purchases: MutableList<Pair<StorePackage, String>>

    @Test
    fun `GIVEN a monthly subscriber with a kept change WHEN undoing THEN buys monthly again and clears it`() = runTest {
        // Given
        prepareScenario(
            status = proStatus(
                planType = ProPlanType.MONTHLY,
                productIdentifier = MONTHLY_PRODUCT,
            ),
        )

        // When
        val result = useCase()

        // Then
        assertEquals(
            expected = Result.success(Unit),
            actual = result,
        )
        assertEquals(
            expected = listOf(monthlyPackage to MONTHLY_PRODUCT),
            actual = purchases,
        )
        assertNull(pendingPlanChangeRepository.pendingPlanChange.value)
    }

    @Test
    fun `GIVEN an annual subscriber with a kept change WHEN undoing THEN buys annual replacing its product`() =
        runTest {
            // Given
            prepareScenario(
                status = proStatus(
                    planType = ProPlanType.ANNUAL,
                    productIdentifier = ANNUAL_PRODUCT,
                ),
            )

            // When
            val result = useCase()

            // Then
            assertEquals(
                expected = Result.success(Unit),
                actual = result,
            )
            assertEquals(
                expected = listOf(annualPackage to ANNUAL_PRODUCT),
                actual = purchases,
            )
        }

    @Test
    fun `GIVEN the subscriber cancels the store sheet WHEN undoing THEN returns the cancel and keeps the change`() =
        runTest {
            // Given
            prepareScenario(
                status = proStatus(
                    planType = ProPlanType.MONTHLY,
                    productIdentifier = MONTHLY_PRODUCT,
                ),
                purchase = { Result.failure(BillingException.UserCancelled()) },
            )

            // When
            val result = useCase()

            // Then
            assertIs<BillingException.UserCancelled>(result.exceptionOrNull())
            assertEquals(
                expected = keptChange(),
                actual = pendingPlanChangeRepository.pendingPlanChange.value,
            )
        }

    @Test
    fun `GIVEN a free user WHEN undoing THEN fails without buying and keeps the change`() = runTest {
        // Given
        prepareScenario(status = SubscriptionStatus.Free)

        // When
        val result = useCase()

        // Then
        assertTrue(result.isFailure)
        assertTrue(purchases.isEmpty())
        assertEquals(
            expected = keptChange(),
            actual = pendingPlanChangeRepository.pendingPlanChange.value,
        )
    }

    @Test
    fun `GIVEN a subscriber on an unknown plan WHEN undoing THEN fails without buying`() = runTest {
        // Given
        prepareScenario(
            status = proStatus(
                planType = ProPlanType.UNKNOWN,
                productIdentifier = "rc_promo_pro",
            ),
        )

        // When
        val result = useCase()

        // Then
        assertTrue(result.isFailure)
        assertTrue(purchases.isEmpty())
    }

    @Test
    fun `GIVEN no package sells the current plan WHEN undoing THEN fails without buying`() = runTest {
        // Given
        prepareScenario(
            status = proStatus(
                planType = ProPlanType.MONTHLY,
                productIdentifier = MONTHLY_PRODUCT,
            ),
            offerings = Result.success(listOf(annualPackage)),
        )

        // When
        val result = useCase()

        // Then
        assertTrue(result.isFailure)
        assertTrue(purchases.isEmpty())
    }

    @Test
    fun `GIVEN the offerings fail to load WHEN undoing THEN returns their failure and keeps the change`() = runTest {
        // Given
        prepareScenario(
            status = proStatus(
                planType = ProPlanType.MONTHLY,
                productIdentifier = MONTHLY_PRODUCT,
            ),
            offerings = Result.failure(BillingException.NetworkError()),
        )

        // When
        val result = useCase()

        // Then
        assertIs<BillingException.NetworkError>(result.exceptionOrNull())
        assertEquals(
            expected = keptChange(),
            actual = pendingPlanChangeRepository.pendingPlanChange.value,
        )
    }

    @Test
    fun `GIVEN the purchase is cancelled as a coroutine WHEN undoing THEN the cancellation propagates`() = runTest {
        // Given
        prepareScenario(
            status = proStatus(
                planType = ProPlanType.MONTHLY,
                productIdentifier = MONTHLY_PRODUCT,
            ),
            purchase = { throw CancellationException("screen closed") },
        )

        // When
        val result = runCatching { useCase() }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    private fun proStatus(
        planType: ProPlanType,
        productIdentifier: String,
    ): SubscriptionStatus.Pro = SubscriptionStatus.Pro(
        planType = planType,
        productIdentifier = productIdentifier,
        purchaseTimestamp = null,
        expirationTimestamp = expirationTimestamp,
        willRenew = true,
        store = PurchaseStore.APP_STORE,
        managementUrl = null,
        failedPayment = null,
    )

    private fun keptChange(): PendingPlanChange = PendingPlanChange(
        targetPlan = ProPlanType.ANNUAL,
        fromProductIdentifier = MONTHLY_PRODUCT,
        effectiveTimestamp = expirationTimestamp,
    )

    private fun prepareScenario(
        status: SubscriptionStatus,
        offerings: Result<List<StorePackage>> = Result.success(listOf(monthlyPackage, annualPackage)),
        purchase: suspend () -> Result<Unit> = { Result.success(Unit) },
    ) {
        pendingPlanChangeRepository = FakePendingPlanChangeRepository(initial = keptChange())
        purchases = mutableListOf()
        useCase = UndoSubscriptionPlanChangeUseCase(
            purchasePlanReplacingCurrent = PurchasePlanReplacingCurrentUseCase(
                getOfferings = { offerings },
                getPlanChangePurchaseResult = { storePackage, oldProductIdentifier ->
                    purchases += storePackage to oldProductIdentifier
                    purchase().map { (status as? SubscriptionStatus.Pro)?.planType }
                },
                getSubscriptionStatusFlow = { flowOf(status) },
            ),
            pendingPlanChangeRepository = pendingPlanChangeRepository,
        )
    }

    private companion object {
        const val MONTHLY_PRODUCT = "com.quare.bibleplanner.premium.monthly"
        const val ANNUAL_PRODUCT = "com.quare.bibleplanner.premium.annual"
    }
}

private fun planPackage(type: StorePackageType): StorePackage = StorePackage(
    identifier = "\$rc_${type.name.lowercase()}",
    priceString = "R$ 9,90",
    priceMicros = 9_900_000,
    title = type.name,
    description = type.name,
    type = type,
    originalObject = null,
)
