package com.quare.bibleplanner

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.devsignin.di.appleDevSignInModule
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.provider.ads.domain.service.AdsConsentDataSource
import com.quare.bibleplanner.core.provider.ads.domain.service.RewardedAdDataSource
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.billing.configureRevenueCat
import com.quare.bibleplanner.core.provider.crashlytics.configure
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.core.provider.language.di.appleLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingNotifications
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigDataSource
import com.quare.bibleplanner.core.watchlink.di.pairedWatchModule
import com.quare.bibleplanner.core.watchlink.domain.WatchConnectedNotifier
import com.quare.bibleplanner.di.initializeKoin
import com.quare.bibleplanner.feature.applanguage.di.appleAppLanguageModule
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloader
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloaderFacade
import com.quare.bibleplanner.feature.login.di.appleLoginModule
import com.quare.bibleplanner.notification.IosBibleDownloadLiveActivity
import com.quare.bibleplanner.notification.IosBibleVersionDownloadNotifier
import com.quare.bibleplanner.notification.IosEpisodeDownloadLiveActivity
import com.quare.bibleplanner.notification.IosEpisodeDownloadNotifier
import com.quare.bibleplanner.notification.IosReadingReminderNotifications
import com.quare.bibleplanner.review.AppleReviewRequester
import com.quare.bibleplanner.review.createAppleReviewModule
import com.quare.bibleplanner.storescreenshots.createStoreScreenshotsModules
import com.quare.bibleplanner.watch.IosWatchConnectedNotifier
import com.quare.bibleplanner.watch.PairedAppleWatchListener
import com.quare.bibleplanner.watch.WatchPhoneLinkOpener
import com.quare.bibleplanner.worker.IosBibleVersionDownloaderFacade
import com.quare.bibleplanner.worker.IosDownloadBackgroundTask
import com.quare.bibleplanner.worker.IosEpisodeDownloadKeeper
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.experimental.ExperimentalNativeApi
import kotlin.time.Clock

private var isInitialized = false

// Why: iOSApp.init is the only caller; the guard is defensive, since Koin can start only once per process.
@OptIn(ExperimentalNativeApi::class)
fun initializeKoinForIos(
    remoteConfigService: RemoteConfigDataSource,
    analyticsService: AnalyticsService,
    crashReporter: CrashReporter,
    bibleDownloadLiveActivity: IosBibleDownloadLiveActivity,
    episodeDownloadLiveActivity: IosEpisodeDownloadLiveActivity,
    reviewRequester: AppleReviewRequester,
    rewardedAdDataSource: RewardedAdDataSource,
    adsConsentDataSource: AdsConsentDataSource,
    appCheckTokenProvider: AppCheckTokenProvider,
) {
    if (isInitialized) return
    try {
        initializeKoin(
            platformModules = listOf(
                appleAppLanguageModule,
                appleLanguageProviderModule,
                appleLoginModule,
                appleDevSignInModule,
                languageProviderModule,
                createAppleReviewModule(reviewRequester),
                module {
                    single { getDatabaseBuilder() }
                    single { remoteConfigService }
                    single { analyticsService }
                    single { crashReporter }
                    single { rewardedAdDataSource }
                    single { adsConsentDataSource }
                    single { bibleDownloadLiveActivity }
                    single { episodeDownloadLiveActivity }
                    single<AppCheckTokenProvider> { appCheckTokenProvider }
                    singleOf(::IosBibleVersionDownloadNotifier).bind<BibleVersionDownloadNotifier>()
                    includes(pairedWatchModule)
                    singleOf(::IosWatchConnectedNotifier).bind<WatchConnectedNotifier>()
                    singleOf(::WatchPhoneLinkOpener)
                    single {
                        PairedAppleWatchListener(
                            answerPairedWatch = inject(),
                            watchPhoneLinkOpener = inject(),
                            applicationScope = get(),
                        )
                    }
                    singleOf(::IosReadingReminderNotifications).bind<PlannedReadingNotifications>()
                    single {
                        PlannedReadingReminderScheduler(
                            repository = get(),
                            observeActiveReadingReminder = get(),
                            observeUnreadReadingReminders = get(),
                            getAppLanguageFlow = get(),
                            notifications = get(),
                            appForegroundStateHolder = get(),
                            timeZoneProvider = get(),
                            clock = Clock.System,
                        )
                    }.bind<ReadingReminderScheduler>()
                    singleOf(::InProcessBibleVersionDownloader)
                    singleOf(::InProcessBibleVersionDownloaderFacade)
                    singleOf(::IosDownloadBackgroundTask)
                    singleOf(::IosEpisodeDownloadKeeper).bind<EpisodeDownloadKeeper>()
                    single<EpisodeDownloadNotifier> {
                        IosEpisodeDownloadNotifier(
                            liveActivity = get(),
                            appForegroundStateHolder = get(),
                            episodesRepository = inject(),
                        )
                    }
                    singleOf(::IosBibleVersionDownloaderFacade).bind<BibleVersionDownloaderFacade>()
                },
            ) + createStoreScreenshotsModules(),
        )
        KoinPlatform.getKoin().get<IosBibleVersionDownloaderFacade>().startResumingInterruptedDownloads()
        IosEpisodeDownloadKeeper.startResumingInterruptedDownloads(KoinPlatform.getKoin().get())
        configureRevenueCat(isDebug = Platform.isDebugBinary)
        crashReporter.configure(isDebug = Platform.isDebugBinary)
        // Why: a message may already be waiting, and answering it can fail.
        KoinPlatform.getKoin().get<PairedAppleWatchListener>().start()
        isInitialized = true
    } catch (e: Exception) {
        Logger.e(e) { "Error initializing Koin for iOS" }
    }
}
