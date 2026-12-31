package com.quare.bibleplanner.wear.di

import com.quare.bibleplanner.core.chapterlistening.data.service.ListeningServiceExtension
import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import com.quare.bibleplanner.core.watch.domain.audio.KeepWatchAwake
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.domain.usecase.RequestPhoneApproval
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleStaleWatchSync
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.audio.KeepWearAwake
import com.quare.bibleplanner.wear.audio.WearAudioOutput
import com.quare.bibleplanner.wear.connect.WearConnectViewModel
import com.quare.bibleplanner.wear.day.WearDayViewModel
import com.quare.bibleplanner.wear.daycomplete.WearDayCompleteViewModel
import com.quare.bibleplanner.wear.episodes.WearEpisodeListViewModel
import com.quare.bibleplanner.wear.episodes.WearEpisodePlayerViewModel
import com.quare.bibleplanner.wear.episodes.WearEpisodesViewModel
import com.quare.bibleplanner.wear.glance.RefreshWearGlances
import com.quare.bibleplanner.wear.listening.WearListeningViewModel
import com.quare.bibleplanner.wear.nowplaying.WearListeningServiceExtension
import com.quare.bibleplanner.wear.nowplaying.WearNowPlayingViewModel
import com.quare.bibleplanner.wear.phone.OpenOnWearPhone
import com.quare.bibleplanner.wear.phone.RequestWearPhoneApproval
import com.quare.bibleplanner.wear.reader.WearChapterViewModel
import com.quare.bibleplanner.wear.reader.WearReaderViewModel
import com.quare.bibleplanner.wear.sync.ScheduleStaleWearSync
import com.quare.bibleplanner.wear.sync.ScheduleWearSync
import com.quare.bibleplanner.wear.today.WearTodayViewModel
import com.quare.bibleplanner.wear.version.WearBibleVersionViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module

internal val wearAppModule: Module = module {
    single { getDatabaseBuilder(androidContext()) }
    single<RequestPhoneApproval> { RequestWearPhoneApproval(androidContext()) }
    single<OpenOnPhone> { OpenOnWearPhone(androidContext()) }
    single<WatchAudioOutput> { WearAudioOutput(androidContext()) }
    single<KeepWatchAwake> { KeepWearAwake(androidContext()) }
    /*
     * Why: the secret is a string resource only the debug build type fills, so a shipped build offers no test account.
     * Over devSignInModule's provider, which gives none: this module comes after it in wearModules.
     */
    factory<DevSignInSecretProvider> {
        val context = androidContext()
        DevSignInSecretProvider { context.getString(R.string.dev_sign_in_secret) }
    }
    viewModel { WearConnectViewModel { scope -> get { parametersOf(scope) } } }
    single<ListeningServiceExtension> { WearListeningServiceExtension(androidContext()) }
    viewModel { WearNowPlayingViewModel { scope -> get { parametersOf(scope) } } }
    viewModel { WearTodayViewModel { scope -> get { parametersOf(scope) } } }
    single { RefreshWearGlances(androidContext(), get()) }
    single<ScheduleWatchSync> { ScheduleWearSync(androidContext()) }
    single<ScheduleStaleWatchSync> { ScheduleStaleWearSync(androidContext()) }
    viewModel { (day: PlanDayLocationModel) ->
        WearDayViewModel { scope -> get { parametersOf(day, scope) } }
    }
    viewModel { (day: PlanDayLocationModel, rowIndex: Int?) ->
        WearReaderViewModel { scope -> get { parametersOf(day, rowIndex, scope) } }
    }
    viewModel { (day: PlanDayLocationModel, rowIndex: Int?) ->
        WearListeningViewModel { scope -> get { parametersOf(day, rowIndex, scope) } }
    }
    viewModel { WearBibleVersionViewModel { scope -> get { parametersOf(scope) } } }
    viewModel { WearEpisodesViewModel { scope -> get { parametersOf(scope) } } }
    viewModel { WearEpisodeListViewModel { scope -> get { parametersOf(scope) } } }
    viewModel { (bookId: BookId, episodeNumber: Int, shouldResume: Boolean) ->
        WearEpisodePlayerViewModel { scope -> get { parametersOf(bookId, episodeNumber, shouldResume, scope) } }
    }
    viewModel { (bookId: BookId, chapterNumber: Int) ->
        WearChapterViewModel { scope -> get { parametersOf(bookId, chapterNumber, scope) } }
    }
    viewModel { (day: PlanDayLocationModel) ->
        WearDayCompleteViewModel { scope -> get { parametersOf(day, scope) } }
    }
}
