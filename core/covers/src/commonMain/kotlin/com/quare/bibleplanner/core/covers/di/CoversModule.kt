package com.quare.bibleplanner.core.covers.di

import com.quare.bibleplanner.core.covers.data.datasource.AppCheckCoverFilesSource
import com.quare.bibleplanner.core.covers.data.datasource.CoverDownloader
import com.quare.bibleplanner.core.covers.data.datasource.CoverFilesLocator
import com.quare.bibleplanner.core.covers.data.datasource.CoverFilesSource
import com.quare.bibleplanner.core.covers.data.datasource.CoverLibrary
import com.quare.bibleplanner.core.covers.data.datasource.CoversRemoteDataSource
import com.quare.bibleplanner.core.covers.data.datasource.CoversRemoteDataSourceImpl
import com.quare.bibleplanner.core.covers.data.mapper.COVERS_JSON
import com.quare.bibleplanner.core.covers.data.mapper.CoverGreyMaker
import com.quare.bibleplanner.core.covers.data.mapper.createCoversJson
import com.quare.bibleplanner.core.covers.data.repository.BookFinaleRepositoryImpl
import com.quare.bibleplanner.core.covers.data.repository.CoverRepositoryImpl
import com.quare.bibleplanner.core.covers.data.repository.CoverSettingsRepositoryImpl
import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.covers.domain.finale.BookFinalesImpl
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.repository.CoverSettingsRepository
import com.quare.bibleplanner.core.covers.domain.usecase.GetBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.GetCoverPassages
import com.quare.bibleplanner.core.covers.domain.usecase.MarkBookFinaleSeen
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveBookCoverStates
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCover
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverPassages
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.RefreshCovers
import com.quare.bibleplanner.core.covers.domain.usecase.SetCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.impl.BookCoverStateMapper
import com.quare.bibleplanner.core.covers.domain.usecase.impl.CoverVersesJoiner
import com.quare.bibleplanner.core.covers.domain.usecase.impl.GetBookCoverStateUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.GetCoverPassagesUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.MarkBookFinaleSeenUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.ObserveBookCoverStateUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.ObserveBookCoverStatesUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.ObserveCoverAnimationsEnabledUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.ObserveCoverPassagesUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.ObserveCoverUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.ObserveCoversEnabledUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.RefreshCoversUseCase
import com.quare.bibleplanner.core.covers.domain.usecase.impl.SetCoverAnimationsEnabledUseCase
import com.quare.bibleplanner.core.covers.presentation.finale.BookFinalePlayerFactory
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

internal const val COVERS_DIRECTORY = "covers"

val coversModule = module {
    includes(platformCoversModule)
    single(named(COVERS_JSON)) { createCoversJson() }
    factoryOf(::CoverGreyMaker)
    factoryOf(::CoversRemoteDataSourceImpl).bind<CoversRemoteDataSource>()
    factory<CoverFilesSource> {
        AppCheckCoverFilesSource(
            functions = get(),
            appCheckTokenProvider = get(),
            applicationScope = get(),
            json = get(named(COVERS_JSON)),
        )
    }
    // Why: one for the whole app, so the downloader reads the grant the repository got.
    singleOf(::CoverFilesLocator)
    // Why: one for the whole app, so every screen follows what a download saves.
    single {
        CoverLibrary(
            store = get(),
            json = get(named(COVERS_JSON)),
        )
    }
    factory {
        CoverDownloader(
            remote = get(),
            locator = get(),
            library = get(),
            greyMaker = get(),
            json = get(named(COVERS_JSON)),
        )
    }
    // Why: one for the whole app, so its mutex keeps two screens from downloading the same files.
    single<CoverRepository> {
        CoverRepositoryImpl(
            library = get(),
            locator = get(),
            downloader = get(),
            getBookSlug = get(),
            currentTimestampProvider = get(),
            applicationScope = get(),
            dispatcher = Dispatchers.Default,
        )
    }
    factoryOf(::BookFinaleRepositoryImpl).bind<BookFinaleRepository>()
    factoryOf(::CoverSettingsRepositoryImpl).bind<CoverSettingsRepository>()
    factoryOf(::BookCoverStateMapper)
    factoryOf(::CoverVersesJoiner)
    factoryOf(::ObserveCoversEnabledUseCase).bind<ObserveCoversEnabled>()
    factoryOf(::ObserveCoverUseCase).bind<ObserveCover>()
    factoryOf(::ObserveCoverPassagesUseCase).bind<ObserveCoverPassages>()
    factoryOf(::GetCoverPassagesUseCase).bind<GetCoverPassages>()
    factoryOf(::GetBookCoverStateUseCase).bind<GetBookCoverState>()
    factoryOf(::ObserveBookCoverStatesUseCase).bind<ObserveBookCoverStates>()
    factoryOf(::ObserveBookCoverStateUseCase).bind<ObserveBookCoverState>()
    factoryOf(::MarkBookFinaleSeenUseCase).bind<MarkBookFinaleSeen>()
    factoryOf(::ObserveCoverAnimationsEnabledUseCase).bind<ObserveCoverAnimationsEnabled>()
    factoryOf(::SetCoverAnimationsEnabledUseCase).bind<SetCoverAnimationsEnabled>()
    factoryOf(::RefreshCoversUseCase).bind<RefreshCovers>()
    factoryOf(::BookFinalePlayerFactory)
    // Why: one for the whole app, so two books finished together show one sheet at a time.
    singleOf(::BookFinalesImpl).bind<BookFinales>()
}

// Why: the CoverStore of each platform, and whether its app draws the finale.
internal expect val platformCoversModule: Module
