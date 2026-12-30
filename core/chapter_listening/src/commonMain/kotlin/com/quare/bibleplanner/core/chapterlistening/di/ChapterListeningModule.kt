package com.quare.bibleplanner.core.chapterlistening.di

import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioCacheDataSource
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioCacheDataSourceImpl
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioRemoteDataSource
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioRemoteDataSourceImpl
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ListeningAccountStatusRemoteDataSource
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ListeningAccountStatusRemoteDataSourceImpl
import com.quare.bibleplanner.core.chapterlistening.data.mapper.ChapterAudioMapper
import com.quare.bibleplanner.core.chapterlistening.data.mapper.ListeningAccountStatusMapper
import com.quare.bibleplanner.core.chapterlistening.data.repository.ChapterAudioRepositoryImpl
import com.quare.bibleplanner.core.chapterlistening.data.repository.ChapterListeningSettingsRepositoryImpl
import com.quare.bibleplanner.core.chapterlistening.data.repository.ChapterListeningUnlockRepositoryImpl
import com.quare.bibleplanner.core.chapterlistening.data.repository.ReaderSidePanelRepositoryImpl
import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioFocus
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.controller.createChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeListenedActions
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.episode.createEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterAudioRepository
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ReaderSidePanelRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.AreEpisodesAvailable
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetChapterListeningAccess
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningChapterTitle
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningTimeUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningWordsUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetTodayListeningDay
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.IsChapterOpenOnDevice
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.IsListeningInProgress
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveActiveListeningOwner
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveChapterListeningAvailability
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeAutoPlayEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeShortcutKeys
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeTheaterModeEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveIsChapterListeningEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.RecordChapterListeningUnlock
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.RequestChapterListening
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeAutoPlayEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeShortcutKeys
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeTheaterModeEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.UnlockFreeChapterListening
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.AreEpisodesAvailableUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.GetChapterListeningAccessUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.GetListeningChapterTitleUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.GetTodayListeningDayUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.IsChapterOpenOnDeviceUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.IsListeningInProgressUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.ObserveActiveListeningOwnerUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.ObserveChapterListeningAvailabilityUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.ObserveEpisodeAutoPlayEnabledUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.ObserveEpisodeShortcutKeysUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.ObserveEpisodeTheaterModeEnabledUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.ObserveIsChapterListeningEnabledUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.RecordChapterListeningUnlockUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.RequestChapterListeningUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.SetEpisodeAutoPlayEnabledUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.SetEpisodeShortcutKeysUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.SetEpisodeTheaterModeEnabledUseCase
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl.UnlockFreeChapterListeningUseCase
import com.quare.bibleplanner.core.utils.ioDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.TimeSource

internal const val CACHE_MAX_BYTES = 300L * 1024 * 1024

// Why: a watch has a few gigabytes for everything; this still keeps a week of readings.
internal const val WATCH_CACHE_MAX_BYTES = 100L * 1024 * 1024

internal const val CHAPTER_AUDIO_DIRECTORY = "chapter_audio"
private const val LISTENING_SCOPE = "listeningScope"

val chapterListeningModule = module {
    includes(platformChapterListeningModule)
    singleOf(::ChapterListeningSettingsRepositoryImpl).bind<ChapterListeningSettingsRepository>()
    singleOf(::ReaderSidePanelRepositoryImpl).bind<ReaderSidePanelRepository>()
    singleOf(::ChapterListeningUnlockRepositoryImpl).bind<ChapterListeningUnlockRepository>()
    // Why: its renewal lock only spends a refresh token once while there is a single instance.
    single<ChapterAudioRemoteDataSource> {
        ChapterAudioRemoteDataSourceImpl(
            functions = get(),
            httpClient = get(),
            auth = get(),
            json = get(),
            freshSessionRunner = get(),
        )
    }
    factoryOf(::ListeningAccountStatusRemoteDataSourceImpl).bind<ListeningAccountStatusRemoteDataSource>()
    factoryOf(::ListeningAccountStatusMapper)
    factoryOf(::ChapterAudioMapper)
    singleOf(::ChapterAudioRepositoryImpl).bind<ChapterAudioRepository>()
    factoryOf(::ListeningDateProvider)
    factoryOf(::GetListeningTimeUseCase)
    factoryOf(::GetListeningWordsUseCase)
    factoryOf(::IsChapterOpenOnDeviceUseCase).bind<IsChapterOpenOnDevice>()
    factoryOf(::GetChapterListeningAccessUseCase).bind<GetChapterListeningAccess>()
    factoryOf(::RecordChapterListeningUnlockUseCase).bind<RecordChapterListeningUnlock>()
    factoryOf(::UnlockFreeChapterListeningUseCase).bind<UnlockFreeChapterListening>()
    factoryOf(::RequestChapterListeningUseCase).bind<RequestChapterListening>()
    factoryOf(::ObserveChapterListeningAvailabilityUseCase).bind<ObserveChapterListeningAvailability>()
    factoryOf(::ObserveIsChapterListeningEnabledUseCase).bind<ObserveIsChapterListeningEnabled>()
    factoryOf(::AreEpisodesAvailableUseCase).bind<AreEpisodesAvailable>()
    factoryOf(::ObserveEpisodeAutoPlayEnabledUseCase).bind<ObserveEpisodeAutoPlayEnabled>()
    factoryOf(::ObserveEpisodeShortcutKeysUseCase).bind<ObserveEpisodeShortcutKeys>()
    factoryOf(::ObserveEpisodeTheaterModeEnabledUseCase).bind<ObserveEpisodeTheaterModeEnabled>()
    factoryOf(::SetEpisodeAutoPlayEnabledUseCase).bind<SetEpisodeAutoPlayEnabled>()
    factoryOf(::SetEpisodeShortcutKeysUseCase).bind<SetEpisodeShortcutKeys>()
    factoryOf(::SetEpisodeTheaterModeEnabledUseCase).bind<SetEpisodeTheaterModeEnabled>()
    factoryOf(::GetTodayListeningDayUseCase).bind<GetTodayListeningDay>()
    factoryOf(::GetListeningChapterTitleUseCase).bind<GetListeningChapterTitle>()
    factoryOf(::EpisodePlaybackStarter)
    factoryOf(::EpisodeListenedActions)
    // Why: the player calls back on its own threads, and the listening state is only touched on main.
    single(named(LISTENING_SCOPE)) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    single {
        ListeningAudioFocus(
            scope = get(named(LISTENING_SCOPE)),
            audioPlayer = get(),
            mediaSession = get(),
        )
    }
    single<EpisodePlaybackController> {
        createEpisodePlaybackController(
            scope = get(named(LISTENING_SCOPE)),
            audioFocus = get(),
            episodesRepository = get(),
            progressRepository = get(),
            settingsRepository = get(),
            currentTimestampProvider = get(),
            observeAuthenticatedUserId = get(),
            trackEvent = get(),
            timeSource = TimeSource.Monotonic,
        )
    }
    single<ChapterListeningController> {
        createChapterListeningController(
            scope = get(named(LISTENING_SCOPE)),
            audioFocus = get(),
            settingsRepository = get(),
            chapterAudioRepository = get(),
            getChapterVerseContents = get(),
            getSelectedVersionIdFlow = get(),
            getChapterListeningAccess = get(),
            isChapterOpenOnDevice = get(),
            getAdjacentListeningChapter = get(),
            getListeningChapterTitle = get(),
            getListeningTime = get(),
            getListeningWords = get(),
            trackEvent = get(),
            observeAuthenticatedUserId = get(),
        )
    }
    factory { ObserveListeningAudioOwner { get<ListeningAudioFocus>().owner } }
    factory<IsListeningInProgress> {
        IsListeningInProgressUseCase(
            chapterState = get<ChapterListeningController>().state,
            episodeState = get<EpisodePlaybackController>().state,
        )
    }
    factory<ObserveActiveListeningOwner> {
        ObserveActiveListeningOwnerUseCase(
            focusOwner = get<ListeningAudioFocus>().owner,
            // Why: the states change on every playback tick, while only a session starting or ending matters here.
            hasChapterSession = get<ChapterListeningController>()
                .state
                .map { state -> state.session != null }
                .distinctUntilChanged(),
            hasEpisodeSession = get<EpisodePlaybackController>()
                .state
                .map { state -> state.session != null }
                .distinctUntilChanged(),
            isChapterEnabled = get<ObserveIsChapterListeningEnabled>()(),
            isEpisodeAvailable = get<AreEpisodesAvailable>()(),
        )
    }
}

internal expect val platformChapterListeningModule: Module

// Why: the platforms with a file system keep the audio on disk, in the directory each one binds.
internal fun Module.fileChapterAudioCache(getMaxBytes: () -> Long = { CACHE_MAX_BYTES }) {
    single<ChapterAudioCacheDataSource> {
        ChapterAudioCacheDataSourceImpl(
            directory = get(),
            maxBytes = getMaxBytes(),
            json = get(),
            currentTimestampProvider = get(),
            dispatcher = ioDispatcher,
        )
    }
}
