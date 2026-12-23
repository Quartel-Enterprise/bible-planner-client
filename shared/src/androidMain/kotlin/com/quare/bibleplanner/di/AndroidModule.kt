package com.quare.bibleplanner.di

import com.quare.bibleplanner.MainActivity
import com.quare.bibleplanner.MainActivityViewModel
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.notification.AndroidNotificationBuilderProvider
import com.quare.bibleplanner.core.notification.NotificationBuilderProvider
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloader
import com.quare.bibleplanner.notification.AndroidBibleVersionDownloadNotifier
import com.quare.bibleplanner.notification.AndroidEpisodeDownloadNotifier
import com.quare.bibleplanner.notification.BibleVersionNotificationFactory
import com.quare.bibleplanner.watch.WatchPhoneLinkOpener
import com.quare.bibleplanner.worker.AndroidBibleVersionDownloadRequestFactory
import com.quare.bibleplanner.worker.AndroidBibleVersionDownloaderFacade
import com.quare.bibleplanner.worker.AndroidEpisodeDownloadKeeper
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val androidModule = module {
    single { getDatabaseBuilder(androidContext()) }
    viewModelOf(::MainActivityViewModel)
    single {
        AndroidNotificationBuilderProvider(
            context = androidContext(),
            activityClass = MainActivity::class.java,
        )
    }.bind<NotificationBuilderProvider>()
    singleOf(::BibleVersionNotificationFactory)
    singleOf(::WatchPhoneLinkOpener)
    single { AndroidBibleVersionDownloadNotifier(androidContext(), get()) }.bind<BibleVersionDownloadNotifier>()
    singleOf(::InProcessBibleVersionDownloader)
    singleOf(::AndroidEpisodeDownloadNotifier)
    single<EpisodeDownloadKeeper> { AndroidEpisodeDownloadKeeper(androidContext()) }
    single {
        AndroidBibleVersionDownloaderFacade(
            context = androidContext(),
            requestFactory = AndroidBibleVersionDownloadRequestFactory(),
            inProcessDownloader = get(),
            pauseBibleVersion = get(),
            deleteBibleVersion = get(),
        )
    }.bind<BibleVersionDownloaderFacade>()
}
