package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ManagementUrlMapperTest {
    private lateinit var mapper: ManagementUrlMapper

    @Test
    fun `GIVEN an https page at both levels WHEN mapping THEN returns the one of the subscription`() {
        // Given
        val subscriptionUrl = SUBSCRIPTION_URL
        val customerUrl = CUSTOMER_URL

        // When
        val url = mapper.map(
            store = PurchaseStore.WEB,
            subscriptionUrl = subscriptionUrl,
            customerUrl = customerUrl,
        )

        // Then
        assertEquals(
            expected = SUBSCRIPTION_URL,
            actual = url,
        )
    }

    @Test
    fun `GIVEN an https page only for the subscription WHEN mapping THEN returns it`() {
        // Given
        val unusableCustomerUrls = listOf(null, "", "http://pay.rev.cat/customer", "itms-apps://apps.apple.com/account")

        // When
        val urls = unusableCustomerUrls.map { customerUrl ->
            mapper.map(
                store = PurchaseStore.WEB,
                subscriptionUrl = SUBSCRIPTION_URL,
                customerUrl = customerUrl,
            )
        }

        // Then
        assertEquals(
            expected = List(unusableCustomerUrls.size) { SUBSCRIPTION_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN no subscription url WHEN mapping THEN returns the one of the customer`() {
        // Given
        val subscriptionUrl: String? = null

        // When
        val url = mapper.map(
            store = PurchaseStore.WEB,
            subscriptionUrl = subscriptionUrl,
            customerUrl = CUSTOMER_URL,
        )

        // Then
        assertEquals(
            expected = CUSTOMER_URL,
            actual = url,
        )
    }

    @Test
    fun `GIVEN a blank subscription url WHEN mapping THEN falls back to the one of the customer`() {
        // Given
        val blankUrls = listOf("", "   ", "\n\t")

        // When
        val urls = blankUrls.map(::mapWithUsableCustomerUrl)

        // Then
        assertEquals(
            expected = List(blankUrls.size) { CUSTOMER_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN an http subscription url WHEN mapping THEN falls back to the one of the customer`() {
        // Given
        val subscriptionUrl = "http://pay.rev.cat/subscription"

        // When
        val url = mapWithUsableCustomerUrl(subscriptionUrl)

        // Then
        assertEquals(
            expected = CUSTOMER_URL,
            actual = url,
        )
    }

    @Test
    fun `GIVEN a subscription url of a custom scheme WHEN mapping THEN falls back to the one of the customer`() {
        // Given
        val customSchemeUrls = listOf(
            "javascript:alert(1)",
            "intent://pay.rev.cat/#Intent;scheme=https;end",
            "itms-apps://apps.apple.com/account/subscriptions",
            "file:///etc/hosts",
        )

        // When
        val urls = customSchemeUrls.map(::mapWithUsableCustomerUrl)

        // Then
        assertEquals(
            expected = List(customSchemeUrls.size) { CUSTOMER_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a subscription url with only the https scheme WHEN mapping THEN falls back to the customer one`() {
        // Given
        val bareSchemeUrls = listOf("https://", "  https://  ", "HTTPS://")

        // When
        val urls = bareSchemeUrls.map(::mapWithUsableCustomerUrl)

        // Then
        assertEquals(
            expected = List(bareSchemeUrls.size) { CUSTOMER_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a subscription url that only resembles https WHEN mapping THEN falls back to the one of the customer`() {
        // Given
        val lookalikeUrls = listOf(
            "httpsx://pay.rev.cat/subscription",
            "https:/pay.rev.cat/subscription",
            "https:pay.rev.cat/subscription",
            "javascript:open('https://pay.rev.cat/subscription')",
            "pay.rev.cat/subscription",
        )

        // When
        val urls = lookalikeUrls.map(::mapWithUsableCustomerUrl)

        // Then
        assertEquals(
            expected = List(lookalikeUrls.size) { CUSTOMER_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN no url at either level WHEN mapping THEN returns null`() {
        // Given
        val subscriptionUrl: String? = null
        val customerUrl: String? = null

        // When
        val url = mapper.map(
            store = PurchaseStore.WEB,
            subscriptionUrl = subscriptionUrl,
            customerUrl = customerUrl,
        )

        // Then
        assertNull(url)
    }

    @Test
    fun `GIVEN unusable urls at both levels WHEN mapping THEN returns null`() {
        // Given
        val unusableUrls = listOf(null, "", "  ", "http://pay.rev.cat/manage", "javascript:alert(1)", "https://")
        val pairs = unusableUrls.flatMap { subscriptionUrl ->
            unusableUrls.map { customerUrl ->
                subscriptionUrl to
                    customerUrl
            }
        }

        // When
        val urls = pairs.map { (subscriptionUrl, customerUrl) ->
            mapper.map(
                store = PurchaseStore.WEB,
                subscriptionUrl = subscriptionUrl,
                customerUrl = customerUrl,
            )
        }

        // Then
        assertEquals(
            expected = List(pairs.size) { null },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN an https page surrounded by whitespace WHEN mapping THEN returns it without the whitespace`() {
        // Given
        val subscriptionUrl = "  $SUBSCRIPTION_URL\n"

        // When
        val url = mapper.map(
            store = PurchaseStore.WEB,
            subscriptionUrl = subscriptionUrl,
            customerUrl = null,
        )

        // Then
        assertEquals(
            expected = SUBSCRIPTION_URL,
            actual = url,
        )
    }

    @Test
    fun `GIVEN a customer https page surrounded by whitespace WHEN mapping THEN returns it without the whitespace`() {
        // Given
        val customerUrl = "\t$CUSTOMER_URL "

        // When
        val url = mapper.map(
            store = PurchaseStore.WEB,
            subscriptionUrl = "http://pay.rev.cat/subscription",
            customerUrl = customerUrl,
        )

        // Then
        assertEquals(
            expected = CUSTOMER_URL,
            actual = url,
        )
    }

    @Test
    fun `GIVEN an https page with the scheme in another case WHEN mapping THEN returns it with a lowercase scheme`() {
        // Given
        val mixedCaseUrls = listOf("HTTPS://pay.rev.cat/subscription", "Https://pay.rev.cat/subscription")

        // When
        val urls = mixedCaseUrls.map { subscriptionUrl ->
            mapper.map(
                store = PurchaseStore.WEB,
                subscriptionUrl = subscriptionUrl,
                customerUrl = CUSTOMER_URL,
            )
        }

        // Then
        assertEquals(
            expected = listOf(SUBSCRIPTION_URL, SUBSCRIPTION_URL),
            actual = urls,
        )
    }

    @Test
    fun `GIVEN an https value without a host or with a space inside WHEN mapping THEN falls back to the customer`() {
        // Given
        val brokenUrls = listOf("https:///path", "https://?query", "https://#top", "https://pay.rev.cat/a b")

        // When
        val urls = brokenUrls.map(::mapWithUsableCustomerUrl)

        // Then
        assertEquals(
            expected = brokenUrls.map { CUSTOMER_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a website subscription with an app store page of its own WHEN mapping THEN returns the customer one`() {
        // Given
        val appStorePages = listOf(PLAY_PAGE, APP_STORE_PAGE, "https://Play.Google.com/store/account/subscriptions")

        // When
        val urls = appStorePages.map(::mapWithUsableCustomerUrl)

        // Then
        assertEquals(
            expected = appStorePages.map { CUSTOMER_URL },
            actual = urls,
        )
    }

    @Test
    fun `GIVEN a website subscription with only app store pages WHEN mapping THEN returns null`() {
        // Given
        val subscriptionUrl = APP_STORE_PAGE

        // When
        val url = mapper.map(
            store = PurchaseStore.WEB,
            subscriptionUrl = subscriptionUrl,
            customerUrl = PLAY_PAGE,
        )

        // Then
        assertNull(url)
    }

    @Test
    fun `GIVEN a subscription of an app store or an unknown one WHEN mapping THEN keeps the page of the app store`() {
        // Given
        val stores = listOf(PurchaseStore.PLAY_STORE, PurchaseStore.APP_STORE, null)

        // When
        val urls = stores.map { store ->
            mapper.map(
                store = store,
                subscriptionUrl = PLAY_PAGE,
                customerUrl = null,
            )
        }

        // Then
        assertEquals(
            expected = stores.map { PLAY_PAGE },
            actual = urls,
        )
    }

    @BeforeTest
    fun setUp() {
        mapper = ManagementUrlMapper()
    }

    private fun mapWithUsableCustomerUrl(subscriptionUrl: String?): String? = mapper.map(
        store = PurchaseStore.WEB,
        subscriptionUrl = subscriptionUrl,
        customerUrl = CUSTOMER_URL,
    )

    private companion object {
        const val SUBSCRIPTION_URL = "https://pay.rev.cat/subscription"
        const val CUSTOMER_URL = "https://pay.rev.cat/customer"
        const val PLAY_PAGE = "https://play.google.com/store/account/subscriptions"
        const val APP_STORE_PAGE = "https://apps.apple.com/account/subscriptions"
    }
}
