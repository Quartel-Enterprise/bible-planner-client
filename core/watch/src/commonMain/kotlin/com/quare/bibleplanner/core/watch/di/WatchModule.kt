package com.quare.bibleplanner.core.watch.di

import com.quare.bibleplanner.core.chapterlistening.domain.episode.IsEpisodePlayerScreenAvailable
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetAdjacentListeningChapter
import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.prostatus.domain.usecase.IsProUserUseCase
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.watch.data.repository.WatchAccountRepositoryImpl
import com.quare.bibleplanner.core.watch.data.repository.WatchProStatusRepositoryImpl
import com.quare.bibleplanner.core.watch.data.repository.WatchSyncRepositoryImpl
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import com.quare.bibleplanner.core.watch.domain.repository.WatchProStatusRepository
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import com.quare.bibleplanner.core.watch.domain.startup.InitializeWatchContent
import com.quare.bibleplanner.core.watch.domain.usecase.ClearWatchData
import com.quare.bibleplanner.core.watch.domain.usecase.ClearWatchDataUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.DownloadUpcomingChapters
import com.quare.bibleplanner.core.watch.domain.usecase.DownloadUpcomingChaptersUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.EndRevokedWatchSession
import com.quare.bibleplanner.core.watch.domain.usecase.EndRevokedWatchSessionUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.IsWatchListeningActive
import com.quare.bibleplanner.core.watch.domain.usecase.IsWatchListeningActiveUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.KeepUpcomingChaptersDownloaded
import com.quare.bibleplanner.core.watch.domain.usecase.KeepUpcomingChaptersDownloadedUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchAccount
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchAccountUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSynced
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSyncedUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.MarkDayPassage
import com.quare.bibleplanner.core.watch.domain.usecase.MarkDayPassageUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveChapterVerses
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveChapterVersesUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveQueuedMarks
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveQueuedMarksUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveUpcomingChapters
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveUpcomingChaptersUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchEpisodes
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchEpisodesUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchNowPlaying
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchNowPlayingUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlanUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.RefreshWatchData
import com.quare.bibleplanner.core.watch.domain.usecase.RefreshWatchDataUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContent
import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContentUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.SyncConnectedAccount
import com.quare.bibleplanner.core.watch.domain.usecase.SyncConnectedAccountUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.SyncStaleWatchData
import com.quare.bibleplanner.core.watch.domain.usecase.SyncStaleWatchDataUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.TrackWatchScreen
import com.quare.bibleplanner.core.watch.domain.usecase.TrackWatchScreenUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.WatchDataLock
import com.quare.bibleplanner.core.watch.domain.usecase.WatchListeningOriginHolder
import com.quare.bibleplanner.core.watch.presentation.chapter.WatchChapterPresenter
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectPresenter
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPresenter
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompletePresenter
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListPresenter
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiStateMapper
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerPresenter
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiStateMapper
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesPresenter
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiStateMapper
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlanceTimelinePresenter
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningDayMapper
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningPresenter
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiStateMapper
import com.quare.bibleplanner.core.watch.presentation.nowplaying.WatchNowPlayingPresenter
import com.quare.bibleplanner.core.watch.presentation.reader.WatchChapterTextLoader
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderPresenter
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayPresenter
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionPresenter
import kotlinx.coroutines.CoroutineScope
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: a presenter takes the CoroutineScope of the screen showing it, and its day if any, as Koin parameters.
val watchModule = module {
    singleOf(::WatchSyncRepositoryImpl).bind<WatchSyncRepository>()
    singleOf(::WatchAccountRepositoryImpl).bind<WatchAccountRepository>()
    factoryOf(::ObserveWatchPlanUseCase).bind<ObserveWatchPlan>()
    factoryOf(::ObserveQueuedMarksUseCase).bind<ObserveQueuedMarks>()
    factoryOf(::RefreshWatchDataUseCase).bind<RefreshWatchData>()
    factoryOf(::TrackWatchScreenUseCase).bind<TrackWatchScreen>()
    factoryOf(::ClearWatchDataUseCase).bind<ClearWatchData>()
    singleOf(::WatchDataLock)
    factoryOf(::KeepWatchAccountUseCase).bind<KeepWatchAccount>()
    factoryOf(::SyncConnectedAccountUseCase).bind<SyncConnectedAccount>()
    factoryOf(::EndRevokedWatchSessionUseCase).bind<EndRevokedWatchSession>()
    singleOf(::MarkDayPassageUseCase).bind<MarkDayPassage>()
    factoryOf(::ObserveChapterVersesUseCase).bind<ObserveChapterVerses>()
    factoryOf(::ObserveUpcomingChaptersUseCase).bind<ObserveUpcomingChapters>()
    factoryOf(::DownloadUpcomingChaptersUseCase).bind<DownloadUpcomingChapters>()
    factoryOf(::KeepUpcomingChaptersDownloadedUseCase).bind<KeepUpcomingChaptersDownloaded>()
    factoryOf(::WatchConnectPresenter)
    factoryOf(::KeepWatchSyncedUseCase).bind<KeepWatchSynced>()
    factoryOf(::SeedWatchContentUseCase).bind<SeedWatchContent>()
    singleOf(::InitializeWatchContent)
    factoryOf(::SyncStaleWatchDataUseCase).bind<SyncStaleWatchData>()
    factoryOf(::WatchDayPassagesMapper)
    singleOf(::WatchProStatusRepositoryImpl).bind<WatchProStatusRepository>()
    // Why: what the phone answers with the store billing, which the watch doesn't have.
    factory<IsProUserUseCase> { IsProUserUseCase(get<WatchProStatusRepository>()::loadIsPro) }
    factory<ObserveIsProUser> { ObserveIsProUser(get<WatchProStatusRepository>()::observeIsPro) }
    // Why: a chapter opened by itself stops at its end here; the day's reading goes on through its own chapters.
    factory<GetAdjacentListeningChapter> { GetAdjacentListeningChapter { _, _, _ -> null } }
    factoryOf(::IsWatchListeningActiveUseCase).bind<IsWatchListeningActive>()
    singleOf(::WatchListeningOriginHolder)
    factoryOf(::ObserveWatchNowPlayingUseCase).bind<ObserveWatchNowPlaying>()
    // Why: the shared player writes the book's name with it, and the rest of dayStudyModule is for the AI studies.
    factoryOf(::BookIdWireNameMapper)
    factoryOf(::WatchListeningDayMapper)
    factoryOf(::WatchListeningUiStateMapper)
    // Why: the watch always draws the episode's player, as the phone does.
    factory { IsEpisodePlayerScreenAvailable { true } }
    factoryOf(::ObserveWatchEpisodesUseCase).bind<ObserveWatchEpisodes>()
    factoryOf(::WatchEpisodesUiStateMapper)
    factoryOf(::WatchEpisodeListUiStateMapper)
    factoryOf(::WatchEpisodePlayerUiStateMapper)
    factoryOf(::WatchChapterTextLoader)
    factoryOf(::WatchEpisodesPresenter)
    factoryOf(::WatchEpisodeListPresenter)
    factoryOf(::WatchEpisodePlayerPresenter)
    factoryOf(::WatchChapterPresenter)
    factoryOf(::WatchTodayPresenter)
    factoryOf(::WatchNowPlayingPresenter)
    factoryOf(::WatchBibleVersionPresenter)
    factoryOf(::WatchGlancePresenter)
    factoryOf(::WatchGlanceTimelinePresenter)
    factoryOf(::WatchDayPresenter)
    factoryOf(::WatchDayCompletePresenter)
    // Why: these two are written out because rowIndex may be null, which factoryOf can't tell from a missing parameter.
    factory { (day: PlanDayLocationModel, rowIndex: Int?, coroutineScope: CoroutineScope) ->
        WatchReaderPresenter(
            day = day,
            rowIndex = rowIndex,
            coroutineScope = coroutineScope,
            observeWatchPlan = get(),
            booksRepository = get(),
            watchDayPassagesMapper = get(),
            getSelectedVersionId = get(),
            watchChapterTextLoader = get(),
            markDayPassage = get(),
            isWatchListeningActive = get(),
            trackEvent = get(),
        )
    }
    factory { (day: PlanDayLocationModel, rowIndex: Int?, coroutineScope: CoroutineScope) ->
        WatchListeningPresenter(
            day = day,
            rowIndex = rowIndex,
            coroutineScope = coroutineScope,
            controller = get(),
            watchAudioOutput = get(),
            isWatchListeningActive = get(),
            requestChapterListening = get(),
            watchListeningUiStateMapper = get(),
            markDayPassage = get(),
            openOnPhone = get(),
            trackEvent = get(),
            getSelectedVersionId = get(),
            watchProStatusRepository = get(),
            observeWatchPlan = get(),
            booksRepository = get(),
            watchListeningDayMapper = get(),
            watchListeningOriginHolder = get(),
        )
    }
}
