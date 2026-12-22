package com.quare.bibleplanner.feature.episodes.di

import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.presentation.di.getSavedStateHandleOrEmpty
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveEpisodeCatalog
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveSavedFirstBookSeries
import com.quare.bibleplanner.feature.episodes.domain.usecase.impl.ObserveBookSeriesUseCase
import com.quare.bibleplanner.feature.episodes.domain.usecase.impl.ObserveEpisodeCatalogUseCase
import com.quare.bibleplanner.feature.episodes.domain.usecase.impl.ObserveSavedFirstBookSeriesUseCase
import com.quare.bibleplanner.feature.episodes.presentation.helper.ContinueEpisodeSelector
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCatalogFilter
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCatalogSearcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeDownloadActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLinkShareFeedback
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeListOptions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeListenedActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeMiniPlayerPlacementResolver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePartGrouper
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackStarter
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerCelebration
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerLanguageSwitcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerLineSeeker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerReferenceOpener
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerSavedSettings
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerSeriesActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerShortcutEditor
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerShortcutKeysResolver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerVoteActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeReferenceRouteFinder
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeShareLinkBuilder
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeShareLinkOpener
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeShareLinkParser
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodesVoiceSearch
import com.quare.bibleplanner.feature.episodes.presentation.helper.IsEpisodePlayerScreenAvailable
import com.quare.bibleplanner.feature.episodes.presentation.helper.LoadEpisodeBookNames
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesCompletionCelebrator
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownSeriesCelebrations
import com.quare.bibleplanner.feature.episodes.presentation.helper.isEpisodePlayerScreenDrawn
import com.quare.bibleplanner.feature.episodes.presentation.helper.isEpisodeVolumeInPlayer
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeBookUiMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeMiniPlayerUiModelMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodePlayerUiStateMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.BookEpisodesSectionViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeLinkViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeMiniPlayerViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodePlayerViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodeSeriesViewModel
import com.quare.bibleplanner.feature.episodes.presentation.viewmodel.EpisodesViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val featureEpisodesModule = module {
    factoryOf(::ObserveEpisodeCatalogUseCase).bind<ObserveEpisodeCatalog>()
    factoryOf(::ObserveBookSeriesUseCase).bind<ObserveBookSeries>()
    factoryOf(::ObserveSavedFirstBookSeriesUseCase).bind<ObserveSavedFirstBookSeries>()
    factory { LoadEpisodeBookNames { getBookNames() } }
    factoryOf(::EpisodeLocaleObserver)
    factoryOf(::EpisodeLanguagePicker)
    factoryOf(::EpisodePlayerSavedSettings)
    factoryOf(::EpisodePlayerShortcutEditor)
    factory { EpisodePlayerShortcutKeysResolver(isEpisodeVolumeInPlayer) }
    factoryOf(::EpisodePlayerLineSeeker)
    factoryOf(::SeriesProgressSummarizer)
    factoryOf(::ContinueEpisodeSelector)
    factoryOf(::EpisodePartGrouper)
    factoryOf(::EpisodeRowMapper)
    factoryOf(::EpisodeCatalogSearcher)
    factoryOf(::EpisodeCatalogFilter)
    factoryOf(::EpisodeListOptions)
    factoryOf(::EpisodeBookUiMapper)
    factoryOf(::EpisodesVoiceSearch)
    factory { IsEpisodePlayerScreenAvailable { isEpisodePlayerScreenDrawn } }
    factoryOf(::EpisodeAccessGate)
    factoryOf(::EpisodePlaybackStarter)
    factoryOf(::EpisodePlaybackRequester)
    factoryOf(::EpisodePlaybackFailureWatcher)
    factoryOf(::EpisodeDownloadActions)
    factoryOf(::EpisodeListenedActions)
    factoryOf(::SeriesCompletionCelebrator)
    factoryOf(::EpisodePlayerCelebration)
    factoryOf(::EpisodeReferenceRouteFinder)
    factoryOf(::EpisodePlayerReferenceOpener)
    factoryOf(::EpisodePlayerLanguageSwitcher)
    factoryOf(::EpisodePlayerSeriesActions)
    // Why: one per player screen, which keeps the vote tapped signed out until an account signs in.
    factoryOf(::EpisodePlayerVoteActions)
    factoryOf(::EpisodePlayerUiStateMapper)
    factoryOf(::EpisodeMiniPlayerUiModelMapper)
    factoryOf(::EpisodeMiniPlayerPlacementResolver)
    factoryOf(::EpisodeShareLinkParser)
    factoryOf(::EpisodeShareLinkBuilder)
    factoryOf(::EpisodeLinkShareFeedback)
    // Why: one opener for the app, so a newer link cancels what an older one still waits for.
    singleOf(::EpisodeShareLinkOpener)
    // Why: one count for every player screen and the root's mini player, which reads it.
    singleOf(::ShownEpisodePlayers)
    // Why: the celebrations closed on one screen, read by every other until their synced save lands.
    singleOf(::ShownSeriesCelebrations)
    viewModelOf(::EpisodesViewModel)
    viewModelOf(::EpisodeMiniPlayerViewModel)
    viewModelOf(::EpisodeSeriesViewModel)
    viewModelOf(::BookEpisodesSectionViewModel)
    viewModelOf(::EpisodeLinkViewModel)
    viewModel {
        EpisodePlayerViewModel(
            route = get(),
            playbackController = get(),
            lineSeeker = get(),
            languageSwitcher = get(),
            seriesActions = get(),
            accessGate = get(),
            playbackStarter = get(),
            referenceOpener = get(),
            navigator = get(),
            savedStateHandle = getSavedStateHandleOrEmpty(),
            shownEpisodePlayers = get(),
            celebration = get(),
            uiStateMapper = get(),
            linkShareFeedback = get(),
            savedSettings = get(),
            voteActions = get(),
            trackEvent = get(),
            observeBookSeries = get(),
            localeObserver = get(),
            observeIsProUser = get(),
            observeEpisodeDownloads = get(),
            observeEpisodeDownloadEvents = get(),
        )
    }
}
