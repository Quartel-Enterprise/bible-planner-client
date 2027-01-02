package com.quare.bibleplanner.core.books.di

import com.quare.bibleplanner.core.books.data.InMemoryOwnReadingMarks
import com.quare.bibleplanner.core.books.data.datasource.BibleTextLocalDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleTextRemoteDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleVersionsLocalDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleVersionsLocalDataSourceImpl
import com.quare.bibleplanner.core.books.data.datasource.BibleVersionsRemoteDataSource
import com.quare.bibleplanner.core.books.data.datasource.BibleVersionsRemoteDataSourceImpl
import com.quare.bibleplanner.core.books.data.datasource.BooksLocalDataSource
import com.quare.bibleplanner.core.books.data.mapper.BibleMapper
import com.quare.bibleplanner.core.books.data.mapper.BookFavoriteMapper
import com.quare.bibleplanner.core.books.data.mapper.BooksWithChapterMapper
import com.quare.bibleplanner.core.books.data.mapper.CachedVersionsJsonMapper
import com.quare.bibleplanner.core.books.data.mapper.ChapterReadMapper
import com.quare.bibleplanner.core.books.data.mapper.FileNameToBookIdMapper
import com.quare.bibleplanner.core.books.data.mapper.SupabaseBookAbbreviationMapper
import com.quare.bibleplanner.core.books.data.mapper.VerseReadMapper
import com.quare.bibleplanner.core.books.data.mapper.VersionMapper
import com.quare.bibleplanner.core.books.data.provider.BookMapsProvider
import com.quare.bibleplanner.core.books.data.repository.BibleDownloadFailureRepositoryImpl
import com.quare.bibleplanner.core.books.data.repository.BibleRepositoryImpl
import com.quare.bibleplanner.core.books.data.repository.BibleTextRepositoryImpl
import com.quare.bibleplanner.core.books.data.repository.BibleVersionRepositoryImpl
import com.quare.bibleplanner.core.books.data.repository.BooksRepositoryImpl
import com.quare.bibleplanner.core.books.data.repository.DeletedVersionRepositoryImpl
import com.quare.bibleplanner.core.books.data.sync.ChapterReadLocalStore
import com.quare.bibleplanner.core.books.data.sync.ChapterReadRemoteStore
import com.quare.bibleplanner.core.books.data.sync.FavoritesLocalStore
import com.quare.bibleplanner.core.books.data.sync.FavoritesRemoteStore
import com.quare.bibleplanner.core.books.data.sync.VerseReadLocalStore
import com.quare.bibleplanner.core.books.data.sync.VerseReadRemoteStore
import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.domain.OwnReadingMarks
import com.quare.bibleplanner.core.books.domain.repository.BibleDownloadFailureRepository
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.books.domain.repository.BibleTextRepository
import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.repository.DeletedVersionRepository
import com.quare.bibleplanner.core.books.domain.usecase.CalculateBibleProgressUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ClearLocalReadingDataUseCase
import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapter
import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapterUseCase
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassages
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetBibleVersionsByLanguageUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetChapterIdUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetChapterVerseContents
import com.quare.bibleplanner.core.books.domain.usecase.GetChapterVerseContentsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetChapterVerseTexts
import com.quare.bibleplanner.core.books.domain.usecase.GetChapterVerseTextsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedBibleFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedBibleNameFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetVerseReference
import com.quare.bibleplanner.core.books.domain.usecase.GetVerseReferenceUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesShareContent
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesShareContentUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesWithTextsByChapterIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCaseImpl
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.IsWholeChapterRead
import com.quare.bibleplanner.core.books.domain.usecase.IsWholeChapterReadUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveAccountVersionId
import com.quare.bibleplanner.core.books.domain.usecase.ObserveAccountVersionIdUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleDownloadProblem
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleDownloadProblemUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionDownloadProgress
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionDownloadProgressUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionSyncEnabled
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionSyncEnabledUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionsFailure
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionsFailureUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionsUseCaseImpl
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBooksScreenPreferencesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveSelectedBibleTextSource
import com.quare.bibleplanner.core.books.domain.usecase.ObserveSelectedBibleTextSourceUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveSelectedVersionSync
import com.quare.bibleplanner.core.books.domain.usecase.ObserveSelectedVersionSyncUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ResetAllProgressUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTarget
import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTargetUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SetBibleVersionSyncEnabled
import com.quare.bibleplanner.core.books.domain.usecase.SetBibleVersionSyncEnabledUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersion
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersionUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SyncBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ToggleBookFavoriteUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ToggleWholeChapterReadStatus
import com.quare.bibleplanner.core.books.domain.usecase.ToggleWholeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateBookReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdatePassageReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateSpecificRangeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateWholeBookReadStatusIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateWholeChapterReadStatusUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.search.BookNameSearch
import com.quare.bibleplanner.core.books.presentation.search.BookSearch
import com.quare.bibleplanner.core.provider.supabase.CONTENT_BUCKET
import com.quare.bibleplanner.core.sync.data.OfflineFirstSynchronizer
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.TimeSource

val booksModule = module {
    singleOf(::BooksLocalDataSource)
    factory<BibleVersionsRemoteDataSource> {
        BibleVersionsRemoteDataSourceImpl(
            bucketApi = get(named(CONTENT_BUCKET)),
            json = get(),
        )
    }
    factoryOf(::BibleVersionsLocalDataSourceImpl).bind<BibleVersionsLocalDataSource>()
    factoryOf(::CachedVersionsJsonMapper)
    factoryOf(::SupabaseBookAbbreviationMapper)
    single {
        BibleTextRemoteDataSource(
            supabaseBookAbbreviationMapper = get(),
            bucketApi = get(named(CONTENT_BUCKET)),
        )
    }
    factoryOf(::BibleTextLocalDataSource)
    singleOf(::BibleTextRepositoryImpl).bind<BibleTextRepository>()
    factoryOf(::VersionMapper)
    factoryOf(::BookFavoriteMapper)
    factoryOf(::FavoritesLocalStore)
    factoryOf(::FavoritesRemoteStore)
    factoryOf(::ChapterReadMapper)
    factoryOf(::ChapterReadLocalStore)
    factoryOf(::ChapterReadRemoteStore)
    factoryOf(::VerseReadMapper)
    factoryOf(::VerseReadLocalStore)
    factoryOf(::VerseReadRemoteStore)
    singleOf(::BibleVersionRepositoryImpl).bind<BibleVersionRepository>()
    factoryOf(::BibleMapper)

    singleOf(::BookMapsProvider)

    factoryOf(::BooksWithChapterMapper)
    factoryOf(::FileNameToBookIdMapper)
    factoryOf(::BookGroupMapper)

    singleOf(::BooksRepositoryImpl).bind<BooksRepository>()
    singleOf(::BibleRepositoryImpl).bind<BibleRepository>()
    singleOf(::DeletedVersionRepositoryImpl).bind<DeletedVersionRepository>()

    single<Synchronizer>(named("favoritesSync")) {
        OfflineFirstSynchronizer(
            localStore = get<FavoritesLocalStore>(),
            remoteStore = get<FavoritesRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            runInTransaction = get(),
            logTag = "FavoritesSync",
        )
    }
    single<Synchronizer>(named("chapterReadSync")) {
        OfflineFirstSynchronizer(
            localStore = get<ChapterReadLocalStore>(),
            remoteStore = get<ChapterReadRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            runInTransaction = get(),
            logTag = "ChapterReadSync",
        )
    }
    single<Synchronizer>(named("verseReadSync")) {
        OfflineFirstSynchronizer(
            localStore = get<VerseReadLocalStore>(),
            remoteStore = get<VerseReadRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            runInTransaction = get(),
            logTag = "VerseReadSync",
        )
    }
    factoryOf(::ClearLocalReadingDataUseCase)

    factoryOf(::BookGroupMapper)

    factoryOf(::SyncBibleVersionsUseCase)
    factoryOf(::InitializeBibleVersionsUseCaseImpl).bind<InitializeBibleVersionsUseCase>()
    factoryOf(::ObserveBibleVersionsFailureUseCase).bind<ObserveBibleVersionsFailure>()
    singleOf(::BibleDownloadFailureRepositoryImpl).bind<BibleDownloadFailureRepository>()
    factoryOf(::ObserveBibleDownloadProblemUseCase).bind<ObserveBibleDownloadProblem>()
    factoryOf(::ObserveBibleVersionsUseCaseImpl).bind<ObserveBibleVersionsUseCase>()
    factoryOf(::InitializeBooksIfNeededUseCase)
    factoryOf(::DownloadChapterUseCase).bind<DownloadChapter>()
    factoryOf(::UpdateSpecificRangeChapterReadStatusUseCase)
    factoryOf(::GetBookByIdFlowUseCase)
    factoryOf(::GetVersesWithTextsByChapterIdFlowUseCase)
    factoryOf(::GetSelectedVersionIdFlowUseCase).bind<GetSelectedVersionIdFlow>()
    factoryOf(::SetSelectedVersionUseCase).bind<SetSelectedVersion>()
    factoryOf(::ObserveAccountVersionIdUseCase).bind<ObserveAccountVersionId>()
    factoryOf(::GetBibleVersionsByLanguageUseCase)
    factoryOf(::ObserveBibleVersionSyncEnabledUseCase).bind<ObserveBibleVersionSyncEnabled>()
    factoryOf(::SetBibleVersionSyncEnabledUseCase).bind<SetBibleVersionSyncEnabled>()
    factoryOf(::ObserveSelectedVersionSyncUseCase).bind<ObserveSelectedVersionSync>()
    factoryOf(::GetVersesShareContentUseCase).bind<GetVersesShareContent>()
    factoryOf(::GetChapterVerseTextsUseCase).bind<GetChapterVerseTexts>()
    factoryOf(::GetChapterVerseContentsUseCase).bind<GetChapterVerseContents>()
    factoryOf(::GetVerseReferenceUseCase).bind<GetVerseReference>()
    factoryOf(::FindScripturePassagesUseCase).bind<FindScripturePassages>()
    factoryOf(::ResolveResumeReadTargetUseCase).bind<ResolveResumeReadTarget>()
    factoryOf(::ObserveSelectedBibleTextSourceUseCase).bind<ObserveSelectedBibleTextSource>()
    factoryOf(::BookNameSearch)
    factoryOf(::BookSearch)
    factoryOf(::GetSelectedBibleFlowUseCase)
    factoryOf(::ObserveBibleVersionDownloadProgressUseCase).bind<ObserveBibleVersionDownloadProgress>()
    factoryOf(::GetSelectedBibleNameFlowUseCase)
    singleOf(::BookCompletionNotifier)
    single<OwnReadingMarks> { InMemoryOwnReadingMarks(TimeSource.Monotonic) }
    factoryOf(::UpdatePassageReadStatusUseCase)
    factoryOf(::ResetAllProgressUseCase)
    factoryOf(::ToggleWholeChapterReadStatusUseCase).bind<ToggleWholeChapterReadStatus>()
    factoryOf(::CalculateBibleProgressUseCase)
    factoryOf(::ObserveBooksScreenPreferencesUseCase)
    factoryOf(::GetChapterIdUseCase)
    factoryOf(::ToggleBookFavoriteUseCase)
    factoryOf(::UpdateBookReadStatusUseCase)
    factoryOf(::UpdateWholeBookReadStatusIfNeededUseCase)
    factoryOf(::UpdateWholeChapterReadStatusUseCase)
    factoryOf(::IsWholeChapterReadUseCase).bind<IsWholeChapterRead>()
}
