package com.quare.bibleplanner.core.provider.analytics.di

import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: for tests and tools. The Windows app's bridge and agent-cli each bind a service of their own over it.
internal actual val platformAnalyticsModule: Module = module {
    single<AnalyticsService> { SilentAnalyticsService }
}
