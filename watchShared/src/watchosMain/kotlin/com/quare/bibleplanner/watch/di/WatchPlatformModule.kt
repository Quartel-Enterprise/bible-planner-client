package com.quare.bibleplanner.watch.di

import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.crashlytics.SilentCrashReporter
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.language.di.appleLanguageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.watch.audio.WatchosAudioOutput
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val watchPlatformModule: Module = module {
    includes(appleLanguageProviderModule)
    single { getDatabaseBuilder() }
    singleOf(::WatchosAudioOutput).bind<WatchAudioOutput>()
    // Why: the watch app links no Firebase Analytics nor Crashlytics, so its events and reports go nowhere.
    single<AnalyticsService> { SilentAnalyticsService }
    single<CrashReporter> { SilentCrashReporter }
    // Why: no Apple Watch screen opens anything on the iPhone yet, but Today's presenter can't be built without it.
    single<OpenOnPhone> { OpenOnPhone { false } }
}
