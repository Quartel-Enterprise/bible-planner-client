package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.catalog.ProductSetCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class GetPaymentPageUrlUseCaseTest {
    private val failedPayment = FailedPayment(
        detectedTimestamp = 1_800_000_000_000L,
        proEndTimestamp = null,
    )
    private lateinit var getPaymentPageUrl: GetPaymentPageUrl

    @Test
    fun `GIVEN a Google Play subscription on Android WHEN getting the page THEN opens it without the base plan`() {
        // Given
        prepareScenario(appStore = PurchaseStore.PLAY_STORE)
        val statuses = createStatuses(
            store = PurchaseStore.PLAY_STORE,
            productIdentifier = PLAY_PRODUCT_ID,
            managementUrl = STORE_URL,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { PLAY_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a Google Play subscription in another app WHEN getting the page THEN opens the one of Google Play`() {
        // Given
        prepareScenario(appStore = PurchaseStore.WEB)
        val statuses = createStatuses(
            store = PurchaseStore.PLAY_STORE,
            productIdentifier = PLAY_PRODUCT_ID,
            managementUrl = null,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { PLAY_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a Google Play subscription without a base plan WHEN getting the page THEN opens it by its identifier`() {
        // Given
        prepareScenario(appStore = PurchaseStore.PLAY_STORE)
        val statuses = createStatuses(
            store = PurchaseStore.PLAY_STORE,
            productIdentifier = "bibleplanner.premium",
            managementUrl = null,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { PLAY_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN an App Store subscription in an app of the App Store WHEN getting the page THEN opens its billing`() {
        // Given
        prepareScenario(appStore = PurchaseStore.APP_STORE)
        val statuses = createStatuses(
            store = PurchaseStore.APP_STORE,
            productIdentifier = APPLE_PRODUCT_ID,
            managementUrl = STORE_URL,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { "https://apps.apple.com/account/billing" },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN an App Store subscription on Android WHEN getting the page THEN opens the Apple account`() {
        // Given
        prepareScenario(appStore = PurchaseStore.PLAY_STORE)
        val statuses = createStatuses(
            store = PurchaseStore.APP_STORE,
            productIdentifier = APPLE_PRODUCT_ID,
            managementUrl = STORE_URL,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { APPLE_ACCOUNT_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN an App Store subscription on the website WHEN getting the page THEN opens the Apple account`() {
        // Given
        prepareScenario(appStore = PurchaseStore.WEB)
        val statuses = createStatuses(
            store = PurchaseStore.APP_STORE,
            productIdentifier = APPLE_PRODUCT_ID,
            managementUrl = STORE_URL,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { APPLE_ACCOUNT_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a website subscription with a portal WHEN getting the page THEN opens the portal`() {
        // Given
        prepareScenario(appStore = PurchaseStore.APP_STORE)
        val statuses = createStatuses(
            store = PurchaseStore.WEB,
            productIdentifier = WEB_PRODUCT_ID,
            managementUrl = PORTAL_URL,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { PORTAL_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a website subscription without a portal WHEN getting the page THEN there is none`() {
        // Given
        prepareScenario(appStore = PurchaseStore.WEB)
        val statuses = createStatuses(
            store = PurchaseStore.WEB,
            productIdentifier = WEB_PRODUCT_ID,
            managementUrl = null,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { null },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a granted Pro WHEN getting the page THEN there is none`() {
        // Given
        prepareScenario(appStore = PurchaseStore.WEB)
        val statuses = createStatuses(
            store = null,
            productIdentifier = "rc_promo_pro",
            managementUrl = PORTAL_URL,
        )

        // When
        val urls = statuses.map { status -> getPaymentPageUrl(status) }

        // Then
        assertEquals(
            expected = List(statuses.size) { null },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a Free status WHEN getting the page THEN there is none`() {
        // Given
        prepareScenario(appStore = PurchaseStore.APP_STORE)

        // When
        val url = getPaymentPageUrl(SubscriptionStatus.Free)

        // Then
        assertNull(url)
    }

    // The page is the same for an active subscription and for an ended one, so each case checks both.
    private fun createStatuses(
        store: PurchaseStore?,
        productIdentifier: String,
        managementUrl: String?,
    ): List<SubscriptionStatus> = listOf(
        SubscriptionStatus.Pro(
            planType = ProPlanType.MONTHLY,
            productIdentifier = productIdentifier,
            purchaseTimestamp = null,
            expirationTimestamp = null,
            willRenew = true,
            store = store,
            managementUrl = managementUrl,
            failedPayment = failedPayment,
        ),
        SubscriptionStatus.EndedByFailedPayment(
            productIdentifier = productIdentifier,
            store = store,
            managementUrl = managementUrl,
            failedPayment = failedPayment,
        ),
    )

    private fun prepareScenario(appStore: PurchaseStore) {
        getPaymentPageUrl = GetPaymentPageUrlUseCase(
            appSubscriptionCatalog = ProductSetCatalog(
                store = appStore,
                productIdentifiers = emptySet(),
            ),
        )
    }

    private companion object {
        const val PLAY_PRODUCT_ID = "bibleplanner.premium:bibleplanner-premium-month"
        const val APPLE_PRODUCT_ID = "com.quare.bibleplanner.premium.monthly"
        const val WEB_PRODUCT_ID = "prod_web_1"
        const val STORE_URL = "https://example.com/subscriptions"
        const val PORTAL_URL = "https://pay.rev.cat/portal"
        const val APPLE_ACCOUNT_URL = "https://account.apple.com/"
        const val PLAY_URL =
            "https://play.google.com/store/account/subscriptions?sku=bibleplanner.premium&package=com.quare.bibleplanner"
    }
}
