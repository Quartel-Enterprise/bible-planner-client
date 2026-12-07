package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSourceImpl
import com.quare.bibleplanner.core.episodes.data.datasource.NoAppCheckTokenProvider
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeFailureMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeProgressMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeUrlBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.SeriesMapper
import com.quare.bibleplanner.core.episodes.data.mapper.TimelineMapper
import com.quare.bibleplanner.core.episodes.data.repository.EpisodeProgressRepositoryImpl
import com.quare.bibleplanner.core.episodes.data.repository.EpisodesRepositoryImpl
import com.quare.bibleplanner.core.episodes.data.sync.EpisodeProgressLocalStore
import com.quare.bibleplanner.core.episodes.data.sync.EpisodeProgressRemoteStore
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveIsEpisodesEnabled
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ObserveIsEpisodesEnabledUseCase
import com.quare.bibleplanner.core.sync.data.OfflineFirstSynchronizer
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

val episodesModule = module {
    factoryOf(::BookSlugMapper)
    factoryOf(::EpisodeLanguageMapper)
    factoryOf(::SeriesMapper)
    factoryOf(::TimelineMapper)
    factoryOf(::EpisodeUrlBuilder)
    factoryOf(::EpisodeFailureMapper)
    factoryOf(::EpisodeProgressMapper)
    factoryOf(::TimelineResolver)
    factoryOf(::NoAppCheckTokenProvider).bind<AppCheckTokenProvider>()
    factoryOf(::EpisodesRemoteDataSourceImpl).bind<EpisodesRemoteDataSource>()
    // Why: one instance keeps the series and the grants it already got for the whole session.
    singleOf(::EpisodesRepositoryImpl).bind<EpisodesRepository>()
    factoryOf(::EpisodeProgressRepositoryImpl).bind<EpisodeProgressRepository>()
    factoryOf(::ObserveIsEpisodesEnabledUseCase).bind<ObserveIsEpisodesEnabled>()
    factoryOf(::EpisodeProgressLocalStore)
    factoryOf(::EpisodeProgressRemoteStore)
    single<Synchronizer>(named("episodeProgressSync")) {
        OfflineFirstSynchronizer(
            localStore = get<EpisodeProgressLocalStore>(),
            remoteStore = get<EpisodeProgressRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            logTag = "EpisodeProgressSync",
        )
    }
}
