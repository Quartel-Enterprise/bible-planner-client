package com.quare.bibleplanner.storescreenshots

import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.studyunlock.domain.usecase.GatherAdsConsentIfEnabled
import org.koin.core.module.Module
import org.koin.dsl.module

/*
 * Why: what every platform's capture launch swaps in Koin, its storage aside: a fake Supabase (StoreScreenshotsServer),
 * signed out on every launch so a device signed in to a real account never syncs the seed, the seed's clock, silent
 * analytics, and no ads consent form to cover the screen being captured.
 */
internal fun createStoreScreenshotsModule(
    run: StoreScreenshotsRun,
    clock: StoreScreenshotsClock,
    // Why: Windows' captures ask the server for the covers; Apple's read them from files (StoreScreenshotsCovers).
    coversAccess: StoreScreenshotsCoversAccess? = null,
): Module = module {
    includes(
        createStoreScreenshotsAccountModule(
            clock = clock,
            createServerEngine = {
                StoreScreenshotsServer(
                    language = getSampleLanguage(run.languageTag),
                    coversAccess = coversAccess,
                ).createEngine()
            },
        ),
    )
    single<AnalyticsService> { SilentAnalyticsService }
    factory<GatherAdsConsentIfEnabled> { GatherAdsConsentIfEnabled {} }
}
