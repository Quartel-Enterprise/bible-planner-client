package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.clear.domain.ClearEpisodeDownloadsLocalData
import com.quare.bibleplanner.core.datastore.DataStoreFactory
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeCatalogStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeDownloadFileStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeDownloadFileStoreImpl
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeFilesDownloader
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeMediaOrigin
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeOfflineSource
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodePendingDownloadStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeSeriesFetcher
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeVoteRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeVoteRemoteDataSourceImpl
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSourceImpl
import com.quare.bibleplanner.core.episodes.data.datasource.KeptEpisodeVoteStore
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EPISODES_JSON
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeFailureMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeMediaBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeProgressMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeUrlBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeVoteMapper
import com.quare.bibleplanner.core.episodes.data.mapper.SeriesMapper
import com.quare.bibleplanner.core.episodes.data.mapper.TimelineMapper
import com.quare.bibleplanner.core.episodes.data.mapper.createEpisodesJson
import com.quare.bibleplanner.core.episodes.data.repository.EpisodeAccessRequester
import com.quare.bibleplanner.core.episodes.data.repository.EpisodeDownloadRepositoryImpl
import com.quare.bibleplanner.core.episodes.data.repository.EpisodeProgressRepositoryImpl
import com.quare.bibleplanner.core.episodes.data.repository.EpisodeSeriesAchievementRepositoryImpl
import com.quare.bibleplanner.core.episodes.data.repository.EpisodeVoteRepositoryImpl
import com.quare.bibleplanner.core.episodes.data.repository.EpisodesRepositoryImpl
import com.quare.bibleplanner.core.episodes.data.sync.EpisodeProgressLocalStore
import com.quare.bibleplanner.core.episodes.data.sync.EpisodeProgressRemoteStore
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadCoordinatorImpl
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeSeriesAchievementRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeVoteRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeSuggestionSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.domain.usecase.ApplyKeptEpisodeVote
import com.quare.bibleplanner.core.episodes.domain.usecase.CancelEpisodeDownload
import com.quare.bibleplanner.core.episodes.domain.usecase.DeleteAllEpisodeDownloads
import com.quare.bibleplanner.core.episodes.domain.usecase.DeleteEpisodeDownload
import com.quare.bibleplanner.core.episodes.domain.usecase.FindEpisodeBookId
import com.quare.bibleplanner.core.episodes.domain.usecase.GetEpisodeBookSlug
import com.quare.bibleplanner.core.episodes.domain.usecase.KeepEpisodeVoteForSignIn
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeListened
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeNotListened
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkSeriesCelebrated
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveCelebratedEpisodeCount
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeCatalog
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadEvents
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadedBooks
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloads
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeVote
import com.quare.bibleplanner.core.episodes.domain.usecase.ResumeInterruptedEpisodeDownloads
import com.quare.bibleplanner.core.episodes.domain.usecase.RunInterruptedEpisodeDownload
import com.quare.bibleplanner.core.episodes.domain.usecase.SetEpisodeVote
import com.quare.bibleplanner.core.episodes.domain.usecase.StartEpisodeDownload
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ApplyKeptEpisodeVoteUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.CancelEpisodeDownloadUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.DeleteAllEpisodeDownloadsUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.DeleteEpisodeDownloadUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.FindEpisodeBookIdUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.GetEpisodeBookSlugUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.KeepEpisodeVoteForSignInUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.MarkEpisodeListenedUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.MarkEpisodeNotListenedUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.MarkSeriesCelebratedUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ObserveCelebratedEpisodeCountUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ObserveEpisodeCatalogUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ObserveEpisodeDownloadEventsUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ObserveEpisodeDownloadedBooksUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ObserveEpisodeDownloadsUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ObserveEpisodeVoteUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ResumeInterruptedEpisodeDownloadsUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.RunInterruptedEpisodeDownloadUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.SetEpisodeVoteUseCase
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.StartEpisodeDownloadUseCase
import com.quare.bibleplanner.core.sync.data.OfflineFirstSynchronizer
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.utils.ioDispatcher
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

internal const val EPISODE_DOWNLOADS_DIRECTORY = "episodes"
private const val EPISODE_CATALOG_DATA_STORE = "episode_catalog"

val episodesModule = module {
    includes(platformEpisodesModule)
    factoryOf(::BookSlugMapper)
    factoryOf(::EpisodeLanguageMapper)
    factoryOf(::SeriesMapper)
    // Why: one decoder for the function's answers and the published files, which may leave optional fields out.
    single(named(EPISODES_JSON)) { createEpisodesJson(get()) }
    factory { TimelineMapper(json = get(named(EPISODES_JSON))) }
    factoryOf(::EpisodeUrlBuilder)
    factoryOf(::EpisodeMediaBuilder)
    factoryOf(::EpisodeAccessRequester)
    factoryOf(::EpisodeFailureMapper)
    factoryOf(::EpisodeProgressMapper)
    factoryOf(::TimelineResolver)
    factoryOf(::EpisodeLanguagePicker)
    factoryOf(::SeriesProgressSummarizer)
    factoryOf(::ContinueEpisodeSelector)
    factoryOf(::EpisodeSuggestionSelector)
    factoryOf(::ObserveEpisodeCatalogUseCase).bind<ObserveEpisodeCatalog>()
    factory<EpisodesRemoteDataSource> {
        EpisodesRemoteDataSourceImpl(
            functions = get(),
            httpClient = get(),
            appCheckTokenProvider = get(),
            freshSessionRunner = get(),
            json = get(named(EPISODES_JSON)),
            mediaOrigin = get(),
        )
    }
    // Why: one instance keeps the series and the grants it already got for the whole session.
    // Why: one copy of each published plan for the session, which playing and downloading share.
    singleOf(::EpisodeSeriesFetcher)
    singleOf(::EpisodeMediaOrigin)
    single(named(EPISODE_CATALOG_DATA_STORE)) {
        get<DataStoreFactory>().create(
            name = EPISODE_CATALOG_DATA_STORE,
            isRefetchable = true,
        )
    }
    factory {
        EpisodeCatalogStore(
            dataStore = get(named(EPISODE_CATALOG_DATA_STORE)),
            json = get(named(EPISODES_JSON)),
            mediaOrigin = get(),
            dispatcher = ioDispatcher,
        )
    }
    single<EpisodesRepository> {
        EpisodesRepositoryImpl(
            remoteDataSource = get(),
            seriesFetcher = get(),
            accessRequester = get(),
            offlineSource = get(),
            catalogStore = get(),
            applicationScope = get(),
            currentTimestampProvider = get(),
            getAuthenticatedUserId = get(),
            observeIsProUser = get(),
            bookSlugMapper = get(),
            languageMapper = get(),
            seriesMapper = get(),
            mediaBuilder = get(),
            urlBuilder = get(),
            failureMapper = get(),
            json = get(named(EPISODES_JSON)),
        )
    }
    factory<EpisodeDownloadFileStore> {
        EpisodeDownloadFileStoreImpl(
            directory = get(),
            dispatcher = ioDispatcher,
        )
    }
    factory {
        EpisodePendingDownloadStore(
            fileStore = get(),
            json = get(named(EPISODES_JSON)),
        )
    }
    factoryOf(::EpisodeFilesDownloader)
    single {
        EpisodeDownloadRepositoryImpl(
            dao = get(),
            pendingStore = get(),
            filesDownloader = get(),
            fileStore = get(),
            remoteDataSource = get(),
            seriesFetcher = get(),
            seriesMapper = get(),
            accessRequester = get(),
            mediaBuilder = get(),
            urlBuilder = get(),
            bookSlugMapper = get(),
            languageMapper = get(),
            failureMapper = get(),
            currentTimestampProvider = get(),
            json = get(named(EPISODES_JSON)),
        )
    }
    single<EpisodeDownloadRepository> { get<EpisodeDownloadRepositoryImpl>() }
    single<EpisodeOfflineSource> { get<EpisodeDownloadRepositoryImpl>() }
    // Why: one instance holds the downloads under way, whichever screen started them.
    singleOf(::EpisodeDownloadCoordinatorImpl).bind<EpisodeDownloadCoordinator>()
    factoryOf(::ObserveEpisodeDownloadsUseCase).bind<ObserveEpisodeDownloads>()
    factoryOf(::ObserveEpisodeDownloadedBooksUseCase).bind<ObserveEpisodeDownloadedBooks>()
    factoryOf(::StartEpisodeDownloadUseCase).bind<StartEpisodeDownload>()
    factoryOf(::ResumeInterruptedEpisodeDownloadsUseCase).bind<ResumeInterruptedEpisodeDownloads>()
    factoryOf(::RunInterruptedEpisodeDownloadUseCase).bind<RunInterruptedEpisodeDownload>()
    factoryOf(::CancelEpisodeDownloadUseCase).bind<CancelEpisodeDownload>()
    factoryOf(::DeleteEpisodeDownloadUseCase).bind<DeleteEpisodeDownload>()
    factoryOf(::DeleteAllEpisodeDownloadsUseCase).bind<DeleteAllEpisodeDownloads>()
    factory<ClearEpisodeDownloadsLocalData> {
        val deleteAllEpisodeDownloads = get<DeleteAllEpisodeDownloads>()
        ClearEpisodeDownloadsLocalData { deleteAllEpisodeDownloads() }
    }
    factoryOf(::ObserveEpisodeDownloadEventsUseCase).bind<ObserveEpisodeDownloadEvents>()
    factoryOf(::EpisodeSeriesAchievementRepositoryImpl).bind<EpisodeSeriesAchievementRepository>()
    factoryOf(::ObserveCelebratedEpisodeCountUseCase).bind<ObserveCelebratedEpisodeCount>()
    factoryOf(::MarkSeriesCelebratedUseCase).bind<MarkSeriesCelebrated>()
    factoryOf(::FindEpisodeBookIdUseCase).bind<FindEpisodeBookId>()
    factoryOf(::GetEpisodeBookSlugUseCase).bind<GetEpisodeBookSlug>()
    factoryOf(::MarkEpisodeListenedUseCase).bind<MarkEpisodeListened>()
    factoryOf(::MarkEpisodeNotListenedUseCase).bind<MarkEpisodeNotListened>()
    factoryOf(::EpisodeProgressRepositoryImpl).bind<EpisodeProgressRepository>()
    factoryOf(::EpisodeVoteMapper)
    factoryOf(::EpisodeVoteRemoteDataSourceImpl).bind<EpisodeVoteRemoteDataSource>()
    // Why: one instance keeps the votes the server answered and the ones being saved, whichever screen asks.
    singleOf(::EpisodeVoteRepositoryImpl).bind<EpisodeVoteRepository>()
    factoryOf(::ObserveEpisodeVoteUseCase).bind<ObserveEpisodeVote>()
    factoryOf(::SetEpisodeVoteUseCase).bind<SetEpisodeVote>()
    factoryOf(::KeptEpisodeVoteStore)
    factoryOf(::KeepEpisodeVoteForSignInUseCase).bind<KeepEpisodeVoteForSignIn>()
    factoryOf(::ApplyKeptEpisodeVoteUseCase).bind<ApplyKeptEpisodeVote>()
    factoryOf(::EpisodeProgressLocalStore)
    factoryOf(::EpisodeProgressRemoteStore)
    single<Synchronizer>(named("episodeProgressSync")) {
        OfflineFirstSynchronizer(
            localStore = get<EpisodeProgressLocalStore>(),
            remoteStore = get<EpisodeProgressRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            runInTransaction = get(),
            logTag = "EpisodeProgressSync",
        )
    }
}

internal expect val platformEpisodesModule: Module
