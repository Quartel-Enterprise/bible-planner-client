package com.quare.bibleplanner.watch.di

import com.quare.bibleplanner.core.provider.analytics.SilentAnalyticsService
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.crashlytics.SilentCrashReporter
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.language.di.appleLanguageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.watch.domain.audio.KeepWatchAwake
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.domain.usecase.RequestPhoneApproval
import com.quare.bibleplanner.watch.audio.KeepWatchosAwake
import com.quare.bibleplanner.watch.audio.WatchosAudioOutput
import com.quare.bibleplanner.watch.phone.OpenOnIphone
import com.quare.bibleplanner.watch.phone.PairedIphone
import com.quare.bibleplanner.watch.phone.RequestIphoneApproval
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val watchPlatformModule: Module = module {
    includes(appleLanguageProviderModule)
    single { getDatabaseBuilder() }
    singleOf(::WatchosAudioOutput).bind<WatchAudioOutput>()
    singleOf(::KeepWatchosAwake).bind<KeepWatchAwake>()
    // Why: createWatchReportingModule replaces them in a build that reports. A screenshots launch never does.
    single<AnalyticsService> { SilentAnalyticsService }
    single<CrashReporter> { SilentCrashReporter }
    singleOf(::PairedIphone)
    factoryOf(::RequestIphoneApproval).bind<RequestPhoneApproval>()
    factoryOf(::OpenOnIphone).bind<OpenOnPhone>()
}
