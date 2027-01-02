package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import com.quare.bibleplanner.windows.bridge.screen.books.toState
import com.quare.bibleplanner.windows.bridge.screen.connection.toState
import com.quare.bibleplanner.windows.bridge.screen.search.toState
import kotlin.math.roundToInt

internal class EpisodesMapper {
    fun mapState(state: EpisodesUiState): EpisodesState = EpisodesState(
        content = when (state) {
            EpisodesUiState.Loading -> EpisodesContent.Loading
            is EpisodesUiState.Loaded -> EpisodesContent.Loaded
            is EpisodesUiState.Failed -> mapFailure(state.isAppCheckRejected)
        },
        loaded = (state as? EpisodesUiState.Loaded)?.let(::mapLoaded),
        failureCause = (state as? EpisodesUiState.Failed)?.cause?.toState(),
    )

    // Why: null for a suggestion the state no longer has, since the search may have changed meanwhile.
    fun mapEventOrNull(
        event: EpisodesEvent,
        state: EpisodesUiState,
    ): EpisodesUiEvent? = when (event) {
        is EpisodesEvent.Search -> EpisodesUiEvent.OnSearchQueryChange(event.query)

        is EpisodesEvent.SelectSuggestion ->
            (state as? EpisodesUiState.Loaded)
                ?.searchCorrection
                ?.suggestions
                ?.find { suggestion -> suggestion.id == event.bookId }
                ?.let(EpisodesUiEvent::OnSearchSuggestionClick)

        EpisodesEvent.SubmitSearch -> EpisodesUiEvent.OnSearchSubmit

        is EpisodesEvent.OpenEpisode -> EpisodesUiEvent.OnSearchEpisodeClick(
            bookId = event.bookId,
            episodeNumber = event.episodeNumber,
        )

        is EpisodesEvent.OpenSeries -> EpisodesUiEvent.OnBookClick(
            bookId = event.bookId,
            openBookId = null,
        )

        EpisodesEvent.Continue -> EpisodesUiEvent.OnContinueClick

        EpisodesEvent.ContinueWithPro -> EpisodesUiEvent.OnProContinuationClick

        EpisodesEvent.Retry -> EpisodesUiEvent.OnRetryClick

        EpisodesEvent.OpenFilters -> EpisodesUiEvent.OnToggleFilterMenu

        EpisodesEvent.DismissFilters -> EpisodesUiEvent.OnDismissFilterMenu

        is EpisodesEvent.ToggleFilter -> EpisodesUiEvent.OnToggleFilter(event.filter)

        EpisodesEvent.OpenSort -> EpisodesUiEvent.OnToggleSortMenu

        EpisodesEvent.DismissSort -> EpisodesUiEvent.OnDismissSortMenu

        is EpisodesEvent.SelectSortOrder -> EpisodesUiEvent.OnSortOrderSelect(event.sortOrder)
    }

    // Why: null for the voice search, which this app doesn't have yet.
    fun mapActionOrNull(action: EpisodesUiAction): EpisodeNotice? = when (action) {
        EpisodesUiAction.ShowPlaybackFailure -> EpisodeNotice.PlaybackFailed

        is EpisodesUiAction.StartVoiceRecognition,
        EpisodesUiAction.StopVoiceRecognition,
        EpisodesUiAction.OpenMicrophoneSettings,
        -> null
    }

    fun mapSeries(state: EpisodeSeriesUiState): SeriesState = SeriesState(
        content = when (state) {
            EpisodeSeriesUiState.Loading -> EpisodesContent.Loading
            is EpisodeSeriesUiState.Loaded -> EpisodesContent.Loaded
            EpisodeSeriesUiState.NotPublished -> EpisodesContent.NotPublished
            is EpisodeSeriesUiState.Failed -> mapFailure(state.isAppCheckRejected)
        },
        loaded = (state as? EpisodeSeriesUiState.Loaded)?.let { series ->
            LoadedSeriesState(
                bookId = series.bookId.name,
                name = series.bookName,
                imageUrl = series.coverUrl,
                areCoverAnimationsEnabled = series.areCoverAnimationsEnabled,
                finishedCount = series.listenedCount,
                episodeCount = series.episodeCount,
                percent = series.percent,
                isFinished = series.isCompleted,
                celebratedCount = series.pendingCelebrationEpisodeCount,
                continueAction = series.continueAction?.let(::mapContinue),
                parts = series.parts.map { part ->
                    SeriesPartState(
                        isIntroduction = part.title == EpisodePartTitleModel.Introduction,
                        title = (part.title as? EpisodePartTitleModel.Named)?.title,
                        episodes = part.rows.map(EpisodeRowUiModel::toState),
                    )
                },
                downloads = series.downloads?.let { downloads ->
                    EpisodeDownloadsState(
                        episodes = downloads.items.map { download ->
                            DownloadedEpisodeState(
                                bookId = download.bookId.name,
                                bookName = download.bookName,
                                episodeNumber = download.episodeNumber,
                                language = download.language.toLocaleTag(),
                                bytes = download.sizeBytes,
                            )
                        },
                        totalBytes = downloads.totalBytes,
                    )
                },
            )
        },
        failureCause = (state as? EpisodeSeriesUiState.Failed)?.cause?.toState(),
    )

    // Why: null for a download in a language the app doesn't have.
    fun mapSeriesEventOrNull(event: SeriesEvent): EpisodeSeriesUiEvent? = when (event) {
        is SeriesEvent.OpenEpisode -> EpisodeSeriesUiEvent.OnEpisodeClick(event.episodeNumber)

        SeriesEvent.Continue -> EpisodeSeriesUiEvent.OnContinueClick

        is SeriesEvent.SetFinished -> EpisodeSeriesUiEvent.OnListenedToggle(
            episodeNumber = event.episodeNumber,
            isListened = event.isFinished,
        )

        is SeriesEvent.Download -> EpisodeSeriesUiEvent.OnDownloadClick(event.episodeNumber)

        is SeriesEvent.CancelDownload -> EpisodeSeriesUiEvent.OnCancelDownloadClick(event.episodeNumber)

        is SeriesEvent.DeleteDownload -> EpisodeSeriesUiEvent.OnDeleteDownloadClick(event.episodeNumber)

        SeriesEvent.OpenDownloads -> EpisodeSeriesUiEvent.OnManageDownloadsClick

        is SeriesEvent.DeleteListedDownload -> event.language.toLanguageOrNull()?.let { language ->
            EpisodeSeriesUiEvent.OnDeleteListedDownloadClick(
                bookId = event.bookId,
                episodeNumber = event.episodeNumber,
                language = language,
            )
        }

        SeriesEvent.DeleteAllDownloads -> EpisodeSeriesUiEvent.OnDeleteAllDownloadsClick

        is SeriesEvent.Celebrated -> EpisodeSeriesUiEvent.OnSeriesCompletedShown(event.episodeCount)

        SeriesEvent.Retry -> EpisodeSeriesUiEvent.OnRetryClick

        SeriesEvent.Back -> EpisodeSeriesUiEvent.OnBackClick
    }

    fun mapSeriesAction(action: EpisodeSeriesUiAction): EpisodeNotice = when (action) {
        EpisodeSeriesUiAction.ShowPlaybackFailure -> EpisodeNotice.PlaybackFailed
        is EpisodeSeriesUiAction.ShowDownloadFailure -> EpisodeNotice.DownloadFailed(isStorageFull = action.isNoStorage)
    }

    fun mapBookSeries(state: BookEpisodesSectionUiState): BookSeriesState = BookSeriesState(
        isVisible = state != BookEpisodesSectionUiState.Hidden,
        isComingSoon = state == BookEpisodesSectionUiState.ComingSoon,
        loaded = (state as? BookEpisodesSectionUiState.Loaded)?.let { series ->
            LoadedBookSeriesState(
                bookId = series.bookId.name,
                imageUrl = series.coverUrl,
                areCoverAnimationsEnabled = series.areCoverAnimationsEnabled,
                finishedCount = series.listenedCount,
                episodeCount = series.episodeCount,
                percent = series.percent,
                isFinished = series.isCompleted,
                continueAction = series.continueAction?.let(::mapContinue),
                isStarting = series.isContinueLoading,
            )
        },
    )

    fun mapBookSeriesEvent(event: BookSeriesEvent): BookEpisodesSectionUiEvent = when (event) {
        BookSeriesEvent.Open -> BookEpisodesSectionUiEvent.OnCardClick
        BookSeriesEvent.Continue -> BookEpisodesSectionUiEvent.OnContinueClick
    }

    fun mapBookSeriesAction(action: BookEpisodesSectionUiAction): EpisodeNotice = when (action) {
        BookEpisodesSectionUiAction.ShowPlaybackFailure -> EpisodeNotice.PlaybackFailed
    }

    // Why: the shared state moves ten times a second for the scenes, and a tenth of a percent is all the bar shows.
    fun mapBar(state: EpisodeMiniPlayerUiState): EpisodeBarState = EpisodeBarState(
        playing = state.player?.let { player ->
            EpisodePlayingState(
                title = player.title,
                seriesTitle = player.seriesTitle,
                episodeNumber = player.episodeNumber,
                status = player.status,
                percent = player.progress?.let { progress -> (progress * PER_THOUSAND).roundToInt() / TENTHS },
            )
        },
    )

    fun mapBarEvent(event: EpisodeBarEvent): EpisodeMiniPlayerUiEvent = when (event) {
        EpisodeBarEvent.Open -> EpisodeMiniPlayerUiEvent.OnClick
        EpisodeBarEvent.PlayPause -> EpisodeMiniPlayerUiEvent.OnPlayPauseClick
        EpisodeBarEvent.Close -> EpisodeMiniPlayerUiEvent.OnCloseClick
    }

    private fun mapFailure(isAppCheckRejected: Boolean): EpisodesContent =
        if (isAppCheckRejected) EpisodesContent.Refused else EpisodesContent.Failed

    private fun mapLoaded(state: EpisodesUiState.Loaded): LoadedEpisodesState = LoadedEpisodesState(
        searchQuery = state.searchQuery,
        searchCorrection = state.searchCorrection?.toState(BookId::name),
        referenceNotice = state.searchNotice?.let(BookReferenceNoticeModel::toState),
        continueListening = state.continueListening?.let { episode ->
            ContinueEpisodeState(
                bookName = episode.bookName,
                episodeNumber = episode.episodeNumber,
                title = episode.title,
                imageUrl = episode.thumbnailUrl,
                percent = episode.progressPercent,
                kind = episode.kind,
                isLocked = episode.isLocked,
                minutes = episode.durationMinutes,
                reason = episode.reason,
                isTabIntroduced = episode.isTabIntroduced,
                isFree = episode.isFree,
                proContinuation = episode.proContinuation?.let { proContinuation ->
                    ProContinuationState(
                        bookName = proContinuation.bookName,
                        episodeNumber = proContinuation.episodeNumber,
                        title = proContinuation.title,
                    )
                },
            )
        },
        episodes = state.searchEpisodes.map { episode ->
            FoundEpisodeState(
                bookId = episode.bookId.name,
                bookName = episode.bookName,
                episode = episode.row.toState(),
            )
        },
        groups = state.groups.map { group ->
            SeriesGroupState(
                key = group.group.key,
                series = group.books.map(::mapCard),
            )
        },
        sortedSeries = state.sortedBooks.map(::mapCard),
        filters = state.filterOptions.filter { option -> option.isSelected }.map { option -> option.type },
        sortOrder = state.sortOrder,
        hasFailedSeries = state.hasFailedSeries,
        areCoverAnimationsEnabled = state.areCoverAnimationsEnabled,
    )

    private fun mapCard(book: EpisodeBookUiModel): SeriesCardState = SeriesCardState(
        bookId = book.bookId.name,
        name = book.name,
        imageUrl = book.coverUrl,
        finishedCount = book.listenedCount,
        episodeCount = book.episodeCount,
        percent = book.percent,
        isFinished = book.isCompleted,
        isComingSoon = book.isComingSoon,
        unstartedAccess = book.unstartedAccess,
    )

    private fun mapContinue(action: SeriesContinueUiModel): ContinueActionState = ContinueActionState(
        episodeNumber = action.episodeNumber,
        kind = action.kind,
    )

    private companion object {
        const val PER_THOUSAND = 1000
        const val TENTHS = 10f
    }
}
