package com.quare.bibleplanner.core.verseannotations.di

import com.quare.bibleplanner.core.provider.supabase.NOTE_DRAWINGS_BUCKET
import com.quare.bibleplanner.core.sync.data.OfflineFirstSynchronizer
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.utils.ioDispatcher
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteDrawingCodec
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteStrokeMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.SavedVerseMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.SyncTimestampMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseHighlightMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseHighlightRangeMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseNoteEntityMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseNoteSyncMapper
import com.quare.bibleplanner.core.verseannotations.data.repository.AnnotatedVersionRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.repository.HighlightPaletteRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.repository.LastHighlightColorRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.repository.NoteDrawingRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.repository.SavedVerseRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.repository.VerseHighlightRangeRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.repository.VerseHighlightRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.repository.VerseNoteRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.repository.VerseSelectionRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingRemoteStore
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingSyncRequests
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingSynchronizer
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingTransfer
import com.quare.bibleplanner.core.verseannotations.data.sync.SavedVerseLocalStore
import com.quare.bibleplanner.core.verseannotations.data.sync.SavedVerseRemoteStore
import com.quare.bibleplanner.core.verseannotations.data.sync.VerseHighlightLocalStore
import com.quare.bibleplanner.core.verseannotations.data.sync.VerseHighlightRangeLocalStore
import com.quare.bibleplanner.core.verseannotations.data.sync.VerseHighlightRangeRemoteStore
import com.quare.bibleplanner.core.verseannotations.data.sync.VerseHighlightRemoteStore
import com.quare.bibleplanner.core.verseannotations.data.sync.VerseNoteLocalStore
import com.quare.bibleplanner.core.verseannotations.data.sync.VerseNoteRemoteStore
import com.quare.bibleplanner.core.verseannotations.domain.factory.AnnotatedPassageFactory
import com.quare.bibleplanner.core.verseannotations.domain.factory.HighlightRangePainter
import com.quare.bibleplanner.core.verseannotations.domain.factory.PhraseFragmentFactory
import com.quare.bibleplanner.core.verseannotations.domain.factory.VersePhraseHighlightsFactory
import com.quare.bibleplanner.core.verseannotations.domain.repository.AnnotatedVersionRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.HighlightPaletteRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.LastHighlightColorRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.NoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.SavedVerseRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseNoteRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseSelectionRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.AddCustomHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyPhraseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ClearVerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.DeleteVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetMaxFreeVerseNotesAmount
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetPhraseFragments
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.LoadLastHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveAnnotatedPassages
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterAnnotations
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterMarginNotes
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveHighlightPalette
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveNoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveVerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveVersionAnnotationCounts
import com.quare.bibleplanner.core.verseannotations.domain.usecase.RemoveCustomHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.RemovePassageAnnotations
import com.quare.bibleplanner.core.verseannotations.domain.usecase.RemovePhraseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveLastHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectPhrase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectVerses
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectWholeVerses
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ShouldBlockAddVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.TogglePhraseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ToggleSavedVerses
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ToggleVerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.UndoPhraseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.AddCustomHighlightColorUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ApplyHighlightColorUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ApplyPhraseHighlightUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ClearVerseSelectionUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.DeleteVerseNoteUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.GetMaxFreeVerseNotesAmountUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.GetPhraseFragmentsUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.GetVerseNoteUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.LoadLastHighlightColorUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveAnnotatedPassagesUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveChapterAnnotationsUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveChapterMarginNotesUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveHighlightPaletteUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveNoteDrawingUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveVerseSelectionUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveVersionAnnotationCountsUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.RemoveCustomHighlightColorUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.RemovePassageAnnotationsUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.RemovePhraseHighlightUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SaveLastHighlightColorUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SaveVerseNoteUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SelectPhraseUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SelectVersesUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.SelectWholeVersesUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ShouldBlockAddVerseNoteUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.TogglePhraseHighlightUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ToggleSavedVersesUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ToggleVerseSelectionUseCase
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.UndoPhraseHighlightUseCase
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

val verseAnnotationsModule = module {
    includes(platformVerseAnnotationsModule)

    factoryOf(::SyncTimestampMapper)
    factoryOf(::VerseHighlightMapper)
    factoryOf(::VerseHighlightRangeMapper)
    factoryOf(::SavedVerseMapper)
    factoryOf(::VerseNoteEntityMapper)
    factoryOf(::VerseNoteSyncMapper)
    factoryOf(::NoteStrokeMapper)
    factoryOf(::NoteDrawingCodec)
    factoryOf(::AnnotatedPassageFactory)
    factoryOf(::HighlightRangePainter)
    factoryOf(::VersePhraseHighlightsFactory)
    factoryOf(::PhraseFragmentFactory)

    singleOf(::VerseHighlightRepositoryImpl).bind<VerseHighlightRepository>()
    singleOf(::VerseHighlightRangeRepositoryImpl).bind<VerseHighlightRangeRepository>()
    singleOf(::SavedVerseRepositoryImpl).bind<SavedVerseRepository>()
    singleOf(::VerseNoteRepositoryImpl).bind<VerseNoteRepository>()
    single<NoteDrawingRepository> {
        NoteDrawingRepositoryImpl(
            verseNoteDao = get(),
            fileStore = get(),
            codec = get(),
            requests = get(),
            isSignedOut = get(),
            dispatcher = ioDispatcher,
        )
    }
    singleOf(::HighlightPaletteRepositoryImpl).bind<HighlightPaletteRepository>()
    singleOf(::VerseSelectionRepositoryImpl).bind<VerseSelectionRepository>()
    singleOf(::LastHighlightColorRepositoryImpl).bind<LastHighlightColorRepository>()
    singleOf(::AnnotatedVersionRepositoryImpl).bind<AnnotatedVersionRepository>()

    factoryOf(::ObserveChapterAnnotationsUseCase).bind<ObserveChapterAnnotations>()
    factoryOf(::ApplyHighlightColorUseCase).bind<ApplyHighlightColor>()
    factoryOf(::GetPhraseFragmentsUseCase).bind<GetPhraseFragments>()
    factoryOf(::ApplyPhraseHighlightUseCase).bind<ApplyPhraseHighlight>()
    factoryOf(::RemovePhraseHighlightUseCase).bind<RemovePhraseHighlight>()
    factoryOf(::TogglePhraseHighlightUseCase).bind<TogglePhraseHighlight>()
    factoryOf(::UndoPhraseHighlightUseCase).bind<UndoPhraseHighlight>()
    factoryOf(::ToggleSavedVersesUseCase).bind<ToggleSavedVerses>()
    factoryOf(::SaveVerseNoteUseCase).bind<SaveVerseNote>()
    factoryOf(::GetVerseNoteUseCase).bind<GetVerseNote>()
    factoryOf(::ObserveNoteDrawingUseCase).bind<ObserveNoteDrawing>()
    factoryOf(::ObserveChapterMarginNotesUseCase).bind<ObserveChapterMarginNotes>()
    factoryOf(::DeleteVerseNoteUseCase).bind<DeleteVerseNote>()
    factoryOf(::GetMaxFreeVerseNotesAmountUseCase).bind<GetMaxFreeVerseNotesAmount>()
    factoryOf(::ShouldBlockAddVerseNoteUseCase).bind<ShouldBlockAddVerseNote>()
    factoryOf(::ObserveHighlightPaletteUseCase).bind<ObserveHighlightPalette>()
    factoryOf(::AddCustomHighlightColorUseCase).bind<AddCustomHighlightColor>()
    factoryOf(::RemoveCustomHighlightColorUseCase).bind<RemoveCustomHighlightColor>()
    factoryOf(::ObserveVerseSelectionUseCase).bind<ObserveVerseSelection>()
    factoryOf(::ToggleVerseSelectionUseCase).bind<ToggleVerseSelection>()
    factoryOf(::SelectPhraseUseCase).bind<SelectPhrase>()
    factoryOf(::SelectVersesUseCase).bind<SelectVerses>()
    factoryOf(::SelectWholeVersesUseCase).bind<SelectWholeVerses>()
    factoryOf(::LoadLastHighlightColorUseCase).bind<LoadLastHighlightColor>()
    factoryOf(::SaveLastHighlightColorUseCase).bind<SaveLastHighlightColor>()
    factoryOf(::ClearVerseSelectionUseCase).bind<ClearVerseSelection>()
    factoryOf(::ObserveAnnotatedPassagesUseCase).bind<ObserveAnnotatedPassages>()
    factoryOf(::RemovePassageAnnotationsUseCase).bind<RemovePassageAnnotations>()
    factoryOf(::ObserveVersionAnnotationCountsUseCase).bind<ObserveVersionAnnotationCounts>()

    factoryOf(::VerseHighlightLocalStore)
    factoryOf(::VerseHighlightRemoteStore)
    factoryOf(::VerseHighlightRangeLocalStore)
    factoryOf(::VerseHighlightRangeRemoteStore)
    factoryOf(::SavedVerseLocalStore)
    factoryOf(::SavedVerseRemoteStore)
    singleOf(::NoteDrawingSyncRequests)
    factory {
        NoteDrawingRemoteStore(
            bucketApi = get(named(NOTE_DRAWINGS_BUCKET)),
            supabaseClient = get(),
        )
    }
    singleOf(::NoteDrawingTransfer)
    factoryOf(::VerseNoteLocalStore)
    factoryOf(::VerseNoteRemoteStore)

    single<Synchronizer>(named("verseHighlightSync")) {
        OfflineFirstSynchronizer(
            localStore = get<VerseHighlightLocalStore>(),
            remoteStore = get<VerseHighlightRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            runInTransaction = get(),
            logTag = "VerseHighlightSync",
        )
    }
    single<Synchronizer>(named("verseHighlightRangeSync")) {
        OfflineFirstSynchronizer(
            localStore = get<VerseHighlightRangeLocalStore>(),
            remoteStore = get<VerseHighlightRangeRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            runInTransaction = get(),
            logTag = "VerseHighlightRangeSync",
        )
    }
    single<Synchronizer>(named("savedVerseSync")) {
        OfflineFirstSynchronizer(
            localStore = get<SavedVerseLocalStore>(),
            remoteStore = get<SavedVerseRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            runInTransaction = get(),
            logTag = "SavedVerseSync",
        )
    }
    single<Synchronizer>(named("verseNoteSync")) {
        OfflineFirstSynchronizer(
            localStore = get<VerseNoteLocalStore>(),
            remoteStore = get<VerseNoteRemoteStore>(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
            currentTimestampProvider = get(),
            runInTransaction = get(),
            logTag = "VerseNoteSync",
        )
    }
    single<Synchronizer>(named("noteDrawingSync")) {
        NoteDrawingSynchronizer(
            verseNoteDao = get(),
            fileStore = get(),
            transfer = get(),
            requests = get(),
            networkConnectivityObserver = get(),
            getAuthenticatedUserId = get(),
        )
    }
}

internal const val NOTE_DRAWINGS_DIRECTORY = "note_drawings"

// Why: the drawings sit beside the database that names them, so a backup or a restore keeps both or neither.
internal expect val platformVerseAnnotationsModule: Module
