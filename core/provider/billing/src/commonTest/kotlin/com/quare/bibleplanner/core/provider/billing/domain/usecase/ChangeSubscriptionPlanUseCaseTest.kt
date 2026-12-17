package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.PlanChangeOutcome
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.core.provider.billing.domain.repository.FakePendingPlanChangeRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class ChangeSubscriptionPlanUseCaseTest {
    private val expirationDate = LocalDateTime.parse("2027-01-15T10:00")
    private val withinWait = 4.seconds
    private val pastWait = 6.seconds
    private val unknownStatusWait = 1.seconds
    private val monthlyPackage = storePackage(type = StorePackageType.MONTHLY)
    private val annualPackage = storePackage(type = StorePackageType.ANNUAL)

    private lateinit var useCase: ChangeSubscriptionPlanUseCase
    private lateinit var subscriptionStatus: MutableStateFlow<SubscriptionStatus?>
    private lateinit var pendingPlanChangeRepository: FakePendingPlanChangeRepository
    private lateinit var purchases: MutableList<Pair<StorePackage, String>>

    @Test
    fun `GIVEN a Google Play monthly subscriber WHEN changing to annual THEN applies it and clears the kept change`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = monthlyPro(store = PurchaseStore.PLAY_STORE),
                statusAfterPurchase = annualPro(store = PurchaseStore.PLAY_STORE),
                keptChange = keptChangeToAnnual(),
            )

            // When
            val result = useCase(ProPlanType.ANNUAL)

            // Then
            assertEquals(
                expected = Result.success(PlanChangeOutcome.APPLIED),
                actual = result,
            )
            assertNull(pendingPlanChangeRepository.pendingPlanChange.value)
            assertTrue(pendingPlanChangeRepository.saves.isEmpty())
        }

    @Test
    fun `GIVEN a monthly subscriber WHEN changing to annual THEN buys annual replacing the monthly product`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = monthlyPro(store = PurchaseStore.PLAY_STORE),
                statusAfterPurchase = annualPro(store = PurchaseStore.PLAY_STORE),
            )

            // When
            useCase(ProPlanType.ANNUAL)

            // Then
            assertEquals(
                expected = listOf(annualPackage to MONTHLY_PRODUCT),
                actual = purchases,
            )
        }

    @Test
    fun `GIVEN an annual subscriber WHEN changing to monthly THEN buys monthly replacing the annual product`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = annualPro(store = PurchaseStore.APP_STORE),
                statusAfterPurchase = monthlyPro(store = PurchaseStore.APP_STORE),
            )

            // When
            val result = useCase(ProPlanType.MONTHLY)

            // Then
            assertEquals(
                expected = Result.success(PlanChangeOutcome.APPLIED),
                actual = result,
            )
            assertEquals(
                expected = listOf(monthlyPackage to ANNUAL_PRODUCT),
                actual = purchases,
            )
        }

    @Test
    fun `GIVEN the App Store keeps the plan WHEN changing to annual THEN schedules it for the expiration date`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
                statusAfterPurchase = null,
            )

            // When
            val result = useCase(ProPlanType.ANNUAL)

            // Then
            assertEquals(
                expected = Result.success(PlanChangeOutcome.SCHEDULED),
                actual = result,
            )
            assertEquals(
                expected = listOf(keptChangeToAnnual()),
                actual = pendingPlanChangeRepository.saves,
            )
        }

    @Test
    fun `GIVEN the store reports the new plan within the wait WHEN changing to annual THEN applies the change`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
                statusAfterPurchase = annualPro(store = PurchaseStore.APP_STORE),
                statusUpdateDelay = withinWait,
            )

            // When
            val result = useCase(ProPlanType.ANNUAL)

            // Then
            assertEquals(
                expected = Result.success(PlanChangeOutcome.APPLIED),
                actual = result,
            )
            assertNull(pendingPlanChangeRepository.pendingPlanChange.value)
        }

    @Test
    fun `GIVEN Google Play reports the new plan late WHEN changing to annual THEN applies it and saves none`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = monthlyPro(store = PurchaseStore.PLAY_STORE),
                statusAfterPurchase = annualPro(store = PurchaseStore.PLAY_STORE),
                statusUpdateDelay = pastWait,
            )

            // When
            val result = useCase(ProPlanType.ANNUAL)

            // Then
            assertEquals(
                expected = Result.success(PlanChangeOutcome.APPLIED),
                actual = result,
            )
            assertTrue(pendingPlanChangeRepository.saves.isEmpty())
        }

    @Test
    fun `GIVEN the App Store sheet closed WHEN the screen leaves during the wait THEN the scheduled change is kept`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
                statusAfterPurchase = annualPro(store = PurchaseStore.APP_STORE),
                statusUpdateDelay = pastWait,
            )
            val change = launch { useCase(ProPlanType.ANNUAL) }

            // When
            testScheduler.advanceTimeBy(1.seconds)
            change.cancel()

            // Then
            assertEquals(
                expected = keptChangeToAnnual(),
                actual = pendingPlanChangeRepository.pendingPlanChange.value,
            )
        }

    @Test
    fun `GIVEN the new plan is reported after the wait WHEN changing to annual THEN schedules the change`() = runTest {
        // Given
        prepareScenario(
            initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
            statusAfterPurchase = annualPro(store = PurchaseStore.APP_STORE),
            statusUpdateDelay = pastWait,
        )

        // When
        val result = useCase(ProPlanType.ANNUAL)

        // Then
        assertEquals(
            expected = Result.success(PlanChangeOutcome.SCHEDULED),
            actual = result,
        )
        assertEquals(
            expected = listOf(keptChangeToAnnual()),
            actual = pendingPlanChangeRepository.saves,
        )
    }

    @Test
    fun `GIVEN no expiration date WHEN the store keeps the current plan THEN counts the change as applied`() = runTest {
        // Given
        prepareScenario(
            initialStatus = monthlyPro(store = PurchaseStore.APP_STORE).copy(expirationDate = null),
            statusAfterPurchase = null,
            keptChange = keptChangeToAnnual(),
        )

        // When
        val result = useCase(ProPlanType.ANNUAL)

        // Then
        assertEquals(
            expected = Result.success(PlanChangeOutcome.APPLIED),
            actual = result,
        )
        assertTrue(pendingPlanChangeRepository.saves.isEmpty())
        assertNull(pendingPlanChangeRepository.pendingPlanChange.value)
    }

    @Test
    fun `GIVEN an unknown subscription at first WHEN changing to annual THEN waits for it to replace its product`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = null,
                statusAfterPurchase = null,
            )
            backgroundScope.launch {
                delay(unknownStatusWait)
                subscriptionStatus.value = monthlyPro(store = PurchaseStore.APP_STORE)
            }

            // When
            val result = useCase(ProPlanType.ANNUAL)

            // Then
            assertEquals(
                expected = Result.success(PlanChangeOutcome.SCHEDULED),
                actual = result,
            )
            assertEquals(
                expected = listOf(annualPackage to MONTHLY_PRODUCT),
                actual = purchases,
            )
        }

    @Test
    fun `GIVEN a free user WHEN changing to annual THEN fails without buying`() = runTest {
        // Given
        prepareScenario(
            initialStatus = SubscriptionStatus.Free,
            statusAfterPurchase = null,
        )

        // When
        val result = useCase(ProPlanType.ANNUAL)

        // Then
        assertTrue(result.isFailure)
        assertTrue(purchases.isEmpty())
        assertTrue(pendingPlanChangeRepository.saves.isEmpty())
    }

    @Test
    fun `GIVEN a monthly subscriber WHEN changing to an unknown plan THEN fails without buying`() = runTest {
        // Given
        prepareScenario(
            initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
            statusAfterPurchase = null,
        )

        // When
        val result = useCase(ProPlanType.UNKNOWN)

        // Then
        assertTrue(result.isFailure)
        assertTrue(purchases.isEmpty())
        assertTrue(pendingPlanChangeRepository.saves.isEmpty())
    }

    @Test
    fun `GIVEN no package sells the annual plan WHEN changing to annual THEN fails without buying`() = runTest {
        // Given
        prepareScenario(
            initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
            statusAfterPurchase = null,
            offerings = Result.success(listOf(monthlyPackage)),
        )

        // When
        val result = useCase(ProPlanType.ANNUAL)

        // Then
        assertTrue(result.isFailure)
        assertTrue(purchases.isEmpty())
        assertTrue(pendingPlanChangeRepository.saves.isEmpty())
    }

    @Test
    fun `GIVEN the offerings fail to load WHEN changing to annual THEN returns their failure without buying`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
                statusAfterPurchase = null,
                offerings = Result.failure(BillingException.NetworkError()),
            )

            // When
            val result = useCase(ProPlanType.ANNUAL)

            // Then
            assertIs<BillingException.NetworkError>(result.exceptionOrNull())
            assertTrue(purchases.isEmpty())
            assertTrue(pendingPlanChangeRepository.saves.isEmpty())
        }

    @Test
    fun `GIVEN the store sheet is canceled WHEN changing to annual THEN returns the cancel and keeps nothing`() =
        runTest {
            // Given
            prepareScenario(
                initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
                statusAfterPurchase = null,
                purchase = { Result.failure(BillingException.UserCancelled()) },
            )

            // When
            val result = useCase(ProPlanType.ANNUAL)

            // Then
            assertIs<BillingException.UserCancelled>(result.exceptionOrNull())
            assertTrue(pendingPlanChangeRepository.saves.isEmpty())
            assertEquals(
                expected = 0,
                actual = pendingPlanChangeRepository.clearCount,
            )
        }

    @Test
    fun `GIVEN a coroutine cancellation WHEN changing to annual THEN the cancellation propagates`() = runTest {
        // Given
        prepareScenario(
            initialStatus = monthlyPro(store = PurchaseStore.APP_STORE),
            statusAfterPurchase = null,
            purchase = { throw CancellationException("screen closed") },
        )

        // When
        val result = runCatching { useCase(ProPlanType.ANNUAL) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
        assertTrue(pendingPlanChangeRepository.saves.isEmpty())
    }

    private fun monthlyPro(store: PurchaseStore): SubscriptionStatus.Pro = SubscriptionStatus.Pro(
        planType = ProPlanType.MONTHLY,
        productIdentifier = MONTHLY_PRODUCT,
        purchaseDate = null,
        expirationDate = expirationDate,
        willRenew = true,
        store = store,
        managementUrl = null,
    )

    private fun annualPro(store: PurchaseStore): SubscriptionStatus.Pro = SubscriptionStatus.Pro(
        planType = ProPlanType.ANNUAL,
        productIdentifier = ANNUAL_PRODUCT,
        purchaseDate = null,
        expirationDate = expirationDate,
        willRenew = true,
        store = store,
        managementUrl = null,
    )

    private fun keptChangeToAnnual(): PendingPlanChange = PendingPlanChange(
        targetPlan = ProPlanType.ANNUAL,
        fromProductIdentifier = MONTHLY_PRODUCT,
        effectiveDate = expirationDate,
    )

    private fun TestScope.prepareScenario(
        initialStatus: SubscriptionStatus?,
        statusAfterPurchase: SubscriptionStatus?,
        statusUpdateDelay: Duration = Duration.ZERO,
        keptChange: PendingPlanChange? = null,
        offerings: Result<List<StorePackage>> = Result.success(listOf(monthlyPackage, annualPackage)),
        purchase: suspend () -> Result<Unit> = { Result.success(Unit) },
    ) {
        subscriptionStatus = MutableStateFlow(initialStatus)
        pendingPlanChangeRepository = FakePendingPlanChangeRepository(initial = keptChange)
        purchases = mutableListOf()
        useCase = ChangeSubscriptionPlanUseCase(
            getOfferings = { offerings },
            getPlanChangePurchaseResult = { storePackage, oldProductIdentifier ->
                purchases += storePackage to oldProductIdentifier
                purchase().onSuccess {
                    statusAfterPurchase?.let { status ->
                        backgroundScope.launch {
                            delay(statusUpdateDelay)
                            subscriptionStatus.value = status
                        }
                    }
                }
            },
            getSubscriptionStatusFlow = { subscriptionStatus },
            pendingPlanChangeRepository = pendingPlanChangeRepository,
        )
    }

    private companion object {
        const val MONTHLY_PRODUCT = "com.quare.bibleplanner.premium.monthly"
        const val ANNUAL_PRODUCT = "com.quare.bibleplanner.premium.annual"
    }
}

private fun storePackage(type: StorePackageType): StorePackage = StorePackage(
    identifier = "\$rc_${type.name.lowercase()}",
    priceString = "R$ 9,90",
    priceMicros = 9_900_000,
    title = type.name,
    description = type.name,
    type = type,
    originalObject = null,
)
