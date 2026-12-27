package com.quare.bibleplanner.core.provider.billing.data.config

import com.quare.bibleplanner.core.provider.billing.BuildKonfig
import com.quare.bibleplanner.core.provider.billing.domain.model.BrowserCheckoutApp
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DesktopBillingConfigProviderTest {
    private lateinit var provider: DesktopBillingConfigProvider

    @Test
    fun `GIVEN a debug build of the web app WHEN getting the config THEN sells the current offering in the sandbox`() {
        // Given
        prepareScenario(
            isDebugBuild = true,
            checkoutApp = BrowserCheckoutApp.WEB,
        )

        // When
        val config = provider.getConfig()

        // Then
        assertEquals(
            expected = DesktopBillingConfig(
                apiKey = BuildKonfig.REVENUECAT_WEB_BILLING_SANDBOX_API_KEY,
                purchaseLink = BuildKonfig.REVENUECAT_WEB_PURCHASE_LINK_SANDBOX,
                offeringId = null,
                checkoutPlatform = null,
            ),
            actual = config,
        )
    }

    @Test
    fun `GIVEN a packaged build of the web app WHEN getting the config THEN sells the current offering for real`() {
        // Given
        prepareScenario(
            isDebugBuild = false,
            checkoutApp = BrowserCheckoutApp.WEB,
        )

        // When
        val config = provider.getConfig()

        // Then
        assertEquals(
            expected = DesktopBillingConfig(
                apiKey = BuildKonfig.REVENUECAT_WEB_BILLING_API_KEY,
                purchaseLink = BuildKonfig.REVENUECAT_WEB_PURCHASE_LINK,
                offeringId = null,
                checkoutPlatform = null,
            ),
            actual = config,
        )
    }

    @Test
    fun `GIVEN a debug build of the Windows app WHEN getting the config THEN sells its own offering in the sandbox`() {
        // Given
        prepareScenario(
            isDebugBuild = true,
            checkoutApp = BrowserCheckoutApp.WINDOWS,
        )

        // When
        val config = provider.getConfig()

        // Then
        assertEquals(
            expected = DesktopBillingConfig(
                apiKey = BuildKonfig.REVENUECAT_WEB_BILLING_SANDBOX_API_KEY,
                purchaseLink = BuildKonfig.REVENUECAT_WINDOWS_PURCHASE_LINK_SANDBOX,
                offeringId = "windows",
                checkoutPlatform = "windows",
            ),
            actual = config,
        )
    }

    @Test
    fun `GIVEN a packaged build of the Windows app WHEN getting the config THEN sells its own offering for real`() {
        // Given
        prepareScenario(
            isDebugBuild = false,
            checkoutApp = BrowserCheckoutApp.WINDOWS,
        )

        // When
        val config = provider.getConfig()

        // Then
        assertEquals(
            expected = DesktopBillingConfig(
                apiKey = BuildKonfig.REVENUECAT_WEB_BILLING_API_KEY,
                purchaseLink = BuildKonfig.REVENUECAT_WINDOWS_PURCHASE_LINK,
                offeringId = "windows",
                checkoutPlatform = "windows",
            ),
            actual = config,
        )
    }

    private fun prepareScenario(
        isDebugBuild: Boolean,
        checkoutApp: BrowserCheckoutApp,
    ) {
        provider = DesktopBillingConfigProvider(
            isDebugBuild = isDebugBuild,
            checkoutApp = checkoutApp,
        )
    }
}
