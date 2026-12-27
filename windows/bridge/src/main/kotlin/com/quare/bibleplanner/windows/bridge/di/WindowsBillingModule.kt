package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.provider.billing.domain.model.BrowserCheckoutApp
import com.quare.bibleplanner.core.provider.billing.domain.usecase.OpenUrl
import com.quare.bibleplanner.core.utils.IsDebugBuild
import com.quare.bibleplanner.windows.bridge.screen.paywall.CheckoutPages
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: the JVM always pays in the sandbox, which an installed app must not: only a development build does.
internal fun createWindowsBillingModule(isDevelopment: Boolean): Module = module {
    single<IsDebugBuild> { IsDebugBuild { isDevelopment } }
    single { BrowserCheckoutApp.WINDOWS }
    single { CheckoutPages() }.bind<OpenUrl>()
}
