package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.provider.billing.di.billingProviderModule
import com.quare.bibleplanner.core.provider.billing.domain.model.BrowserCheckoutApp
import com.quare.bibleplanner.core.provider.billing.domain.usecase.OpenUrl
import com.quare.bibleplanner.core.utils.IsDebugBuild
import com.quare.bibleplanner.core.utils.di.utilsModule
import com.quare.bibleplanner.windows.bridge.screen.paywall.CheckoutPages
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

internal class WindowsBillingModuleTest {
    // Why: without these the app would sell the website's offering, open no checkout, or never charge once installed.
    @Test
    fun `GIVEN the shared billing WHEN the Windows module joins it THEN it replaces the choices of the website`() {
        listOf(true, false).forEach { isDevelopment ->
            // Given
            val sharedModules = listOf(utilsModule, billingProviderModule)

            // When
            val koin = koinApplication { modules(sharedModules + createWindowsBillingModule(isDevelopment)) }.koin

            // Then
            assertEquals(BrowserCheckoutApp.WINDOWS, koin.get<BrowserCheckoutApp>())
            assertSame<OpenUrl>(koin.get<CheckoutPages>(), koin.get<OpenUrl>())
            assertEquals(isDevelopment, koin.get<IsDebugBuild>()())
        }
    }
}
