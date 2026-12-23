package com.quare.bibleplanner.core.watchlink.di

import com.quare.bibleplanner.core.watchlink.data.datasource.WatchLinkRemoteDataSource
import com.quare.bibleplanner.core.watchlink.data.datasource.WatchLinkRemoteDataSourceImpl
import com.quare.bibleplanner.core.watchlink.data.mapper.WatchLinkFailureMapper
import com.quare.bibleplanner.core.watchlink.data.repository.WatchLinkRepositoryImpl
import com.quare.bibleplanner.core.watchlink.domain.repository.WatchLinkRepository
import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerWatchLinkRequest
import com.quare.bibleplanner.core.watchlink.domain.usecase.ApproveWatchLink
import com.quare.bibleplanner.core.watchlink.domain.usecase.AwaitWatchLinkConnection
import com.quare.bibleplanner.core.watchlink.domain.usecase.StartWatchLink
import com.quare.bibleplanner.core.watchlink.domain.usecase.impl.AnswerWatchLinkRequestUseCase
import com.quare.bibleplanner.core.watchlink.domain.usecase.impl.ApproveWatchLinkUseCase
import com.quare.bibleplanner.core.watchlink.domain.usecase.impl.AwaitWatchLinkConnectionUseCase
import com.quare.bibleplanner.core.watchlink.domain.usecase.impl.StartWatchLinkUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val watchLinkModule = module {
    factoryOf(::WatchLinkRemoteDataSourceImpl).bind<WatchLinkRemoteDataSource>()
    factoryOf(::WatchLinkFailureMapper)
    factoryOf(::WatchLinkRepositoryImpl).bind<WatchLinkRepository>()
    factoryOf(::StartWatchLinkUseCase).bind<StartWatchLink>()
    factoryOf(::AwaitWatchLinkConnectionUseCase).bind<AwaitWatchLinkConnection>()
    factoryOf(::ApproveWatchLinkUseCase).bind<ApproveWatchLink>()
    factoryOf(::AnswerWatchLinkRequestUseCase).bind<AnswerWatchLinkRequest>()
}
