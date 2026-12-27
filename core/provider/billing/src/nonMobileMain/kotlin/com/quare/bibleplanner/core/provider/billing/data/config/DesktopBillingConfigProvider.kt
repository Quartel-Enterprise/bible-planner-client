package com.quare.bibleplanner.core.provider.billing.data.config

import com.quare.bibleplanner.core.provider.billing.BuildKonfig
import com.quare.bibleplanner.core.provider.billing.domain.model.BrowserCheckoutApp

internal class DesktopBillingConfigProvider(
    private val isDebugBuild: Boolean,
    private val checkoutApp: BrowserCheckoutApp,
) {
    fun getConfig(): DesktopBillingConfig = when (checkoutApp) {
        BrowserCheckoutApp.WEB -> DesktopBillingConfig(
            apiKey = getApiKey(),
            purchaseLink = if (isDebugBuild) {
                BuildKonfig.REVENUECAT_WEB_PURCHASE_LINK_SANDBOX
            } else {
                BuildKonfig.REVENUECAT_WEB_PURCHASE_LINK
            },
            offeringId = null,
            checkoutPlatform = null,
        )

        BrowserCheckoutApp.WINDOWS -> DesktopBillingConfig(
            apiKey = getApiKey(),
            purchaseLink = if (isDebugBuild) {
                BuildKonfig.REVENUECAT_WINDOWS_PURCHASE_LINK_SANDBOX
            } else {
                BuildKonfig.REVENUECAT_WINDOWS_PURCHASE_LINK
            },
            offeringId = WINDOWS_ID,
            checkoutPlatform = WINDOWS_ID,
        )
    }

    private fun getApiKey(): String = if (isDebugBuild) {
        BuildKonfig.REVENUECAT_WEB_BILLING_SANDBOX_API_KEY
    } else {
        BuildKonfig.REVENUECAT_WEB_BILLING_API_KEY
    }

    private companion object {
        const val WINDOWS_ID = "windows"
    }
}
