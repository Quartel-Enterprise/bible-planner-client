package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookAccess
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterGroup
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesProContinuationUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel

private const val APP_CHECK_FAILED_STATUS = "app_check_failed"

/*
 * Why: the mapping of the episodes presenters lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun EpisodesUiState.toJs(): JsEpisodesState = when (this) {
    EpisodesUiState.Loading -> createEmptyEpisodesState(status = "loading")

    // Why: App Check refusing the app has its own status, so the page shows its own message.
    is EpisodesUiState.Failed -> createEmptyEpisodesState(
        status = if (isAppCheckRejected) APP_CHECK_FAILED_STATUS else "failed",
        failureCause = cause?.toJsKey(),
    )

    is EpisodesUiState.Loaded -> JsEpisodesState(
        status = "loaded",
        failureCause = null,
        searchQuery = searchQuery,
        continueListening = continueListening?.toJs(),
        groups = groups.map { it.toJs() }.toTypedArray(),
        searchEpisodes = searchEpisodes
            .map { episode ->
                JsEpisodeSearchEpisode(
                    bookId = episode.bookId.name,
                    bookName = episode.bookName,
                    row = episode.row.toJs(),
                )
            }.toTypedArray(),
        searchNotice = searchNotice?.toJs(),
        searchCorrection = searchCorrection?.toJs(BookId::name),
        isSearchEmpty = isSearchEmpty,
        isFilterEmpty = isFilterEmpty,
        sortOrder = sortOrder?.toJsKey(),
        sortedBooks = sortedBooks.map { it.toJs() }.toTypedArray(),
        filters = filterOptions
            .map { option ->
                JsFilterOption(
                    type = option.type.toJsKey(),
                    isSelected = option.isSelected,
                    group = option.type.group.toJsKey(),
                )
            }.toTypedArray(),
        hasFailedSeries = hasFailedSeries,
        areCoverAnimationsEnabled = areCoverAnimationsEnabled,
        voiceSearch = voiceSearch.toJsKey(),
        voiceTranscript = voiceSearch.toJsTranscript(),
        microphonePicker = microphonePicker?.toJs(),
    )
}

private fun createEmptyEpisodesState(
    status: String,
    failureCause: String? = null,
): JsEpisodesState = JsEpisodesState(
    status = status,
    failureCause = failureCause,
    searchQuery = "",
    continueListening = null,
    groups = emptyArray(),
    searchEpisodes = emptyArray(),
    searchNotice = null,
    searchCorrection = null,
    isSearchEmpty = false,
    isFilterEmpty = false,
    sortOrder = null,
    sortedBooks = emptyArray(),
    filters = emptyArray(),
    hasFailedSeries = false,
    areCoverAnimationsEnabled = false,
    voiceSearch = BookVoiceSearchState.Hidden.toJsKey(),
    voiceTranscript = "",
    microphonePicker = null,
)

private fun EpisodesContinueUiModel.toJs(): JsEpisodesContinue = JsEpisodesContinue(
    bookId = bookId.name,
    bookName = bookName,
    episodeNumber = episodeNumber,
    title = title,
    thumbnailUrl = thumbnailUrl,
    progressPercent = progressPercent,
    durationMinutes = durationMinutes,
    kind = kind.toJsKey(),
    reason = reason.toJsKey(),
    isTabIntroduced = isTabIntroduced,
    isFree = isFree,
    isLocked = isLocked,
    isFinished = isFinished,
    proContinuation = proContinuation?.toJs(),
)

private fun EpisodesProContinuationUiModel.toJs(): JsEpisodesProContinuation = JsEpisodesProContinuation(
    bookName = bookName,
    episodeNumber = episodeNumber,
    title = title,
)

private fun EpisodeSuggestionReason.toJsKey(): String = when (this) {
    EpisodeSuggestionReason.CONTINUE -> "continue"
    EpisodeSuggestionReason.START -> "start"
    EpisodeSuggestionReason.READING_PLAN -> "reading_plan"
    EpisodeSuggestionReason.UP_NEXT -> "up_next"
    EpisodeSuggestionReason.LISTEN_AGAIN -> "listen_again"
}

private fun EpisodeBookAccess.toJsKey(): String = when (this) {
    EpisodeBookAccess.FREE_INTRODUCTION -> "free_introduction"
    EpisodeBookAccess.PRO -> "pro"
    EpisodeBookAccess.INCLUDED -> "included"
}

private fun EpisodeBookGroupUiModel.toJs(): JsEpisodeBookGroup = JsEpisodeBookGroup(
    key = group.key,
    books = books.map { it.toJs() }.toTypedArray(),
)

private fun EpisodeBookUiModel.toJs(): JsEpisodeBook = JsEpisodeBook(
    bookId = bookId.name,
    name = name,
    coverUrl = coverUrl,
    listenedCount = listenedCount,
    episodeCount = episodeCount,
    percent = percent,
    isCompleted = isCompleted,
    isComingSoon = isComingSoon,
    unstartedAccess = unstartedAccess?.toJsKey(),
)

internal fun EpisodeSeriesUiState.toJs(): JsEpisodeSeriesState = when (this) {
    EpisodeSeriesUiState.Loading -> JsEpisodeSeriesState(
        status = "loading",
        failureCause = null,
        series = null,
    )

    EpisodeSeriesUiState.NotPublished -> JsEpisodeSeriesState(
        status = "not_published",
        failureCause = null,
        series = null,
    )

    is EpisodeSeriesUiState.Failed -> JsEpisodeSeriesState(
        status = if (isAppCheckRejected) APP_CHECK_FAILED_STATUS else "failed",
        failureCause = cause?.toJsKey(),
        series = null,
    )

    is EpisodeSeriesUiState.Loaded -> JsEpisodeSeriesState(
        status = "loaded",
        failureCause = null,
        series = JsEpisodeSeries(
            bookId = bookId.name,
            bookName = bookName,
            coverUrl = coverUrl,
            areCoverAnimationsEnabled = areCoverAnimationsEnabled,
            listenedCount = listenedCount,
            episodeCount = episodeCount,
            percent = percent,
            isCompleted = isCompleted,
            pendingCelebrationEpisodeCount = pendingCelebrationEpisodeCount,
            continueAction = continueAction?.toJs(),
            parts = parts.map { it.toJs() }.toTypedArray(),
        ),
    )
}

private fun EpisodePartUiModel.toJs(): JsEpisodePart {
    val partTitle = title
    return JsEpisodePart(
        titleKind = when (partTitle) {
            EpisodePartTitleModel.Introduction -> "introduction"
            is EpisodePartTitleModel.Named -> "named"
            is EpisodePartTitleModel.Range -> "range"
        },
        title = (partTitle as? EpisodePartTitleModel.Named)?.title,
        firstEpisode = (partTitle as? EpisodePartTitleModel.Range)?.firstEpisode,
        lastEpisode = (partTitle as? EpisodePartTitleModel.Range)?.lastEpisode,
        rows = rows.map { it.toJs() }.toTypedArray(),
    )
}

internal fun EpisodeRowUiModel.toJs(): JsEpisodeRow = JsEpisodeRow(
    number = number,
    title = title,
    thumbnailUrl = thumbnailUrl,
    firstChapter = firstChapter,
    lastChapter = lastChapter,
    durationMinutes = durationMinutes,
    progressPercent = progressPercent,
    isFinished = isFinished,
    isLocked = isLocked,
    playback = when (playback) {
        EpisodeRowPlayback.NONE -> "none"
        EpisodeRowPlayback.LOADING -> "loading"
        EpisodeRowPlayback.PLAYING -> "playing"
        EpisodeRowPlayback.PAUSED -> "paused"
    },
)

internal fun BookEpisodesSectionUiState.toJs(): JsBookEpisodesSectionState = when (this) {
    BookEpisodesSectionUiState.Hidden -> createEmptySectionState(status = "hidden")

    BookEpisodesSectionUiState.Loading -> createEmptySectionState(status = "loading")

    BookEpisodesSectionUiState.ComingSoon -> createEmptySectionState(status = "coming_soon")

    is BookEpisodesSectionUiState.Loaded -> JsBookEpisodesSectionState(
        status = "loaded",
        bookId = bookId.name,
        coverUrl = coverUrl,
        areCoverAnimationsEnabled = areCoverAnimationsEnabled,
        episodeCount = episodeCount,
        listenedCount = listenedCount,
        percent = percent,
        isCompleted = isCompleted,
        continueAction = continueAction?.toJs(),
        isContinueLoading = isContinueLoading,
    )
}

private fun createEmptySectionState(status: String): JsBookEpisodesSectionState = JsBookEpisodesSectionState(
    status = status,
    bookId = null,
    coverUrl = null,
    areCoverAnimationsEnabled = false,
    episodeCount = 0,
    listenedCount = 0,
    percent = 0,
    isCompleted = false,
    continueAction = null,
    isContinueLoading = false,
)

private fun SeriesContinueUiModel.toJs(): JsSeriesContinue = JsSeriesContinue(
    episodeNumber = episodeNumber,
    kind = kind.toJsKey(),
)

private fun ContinueEpisodeKind.toJsKey(): String = when (this) {
    ContinueEpisodeKind.CONTINUE -> "continue"
    ContinueEpisodeKind.START -> "start"
    ContinueEpisodeKind.LISTEN_AGAIN -> "listen_again"
}

internal fun EpisodeMiniPlayerUiModel.toJs(): JsEpisodeMiniPlayer = JsEpisodeMiniPlayer(
    bookId = bookId.name,
    episodeNumber = episodeNumber,
    title = title,
    seriesTitle = seriesTitle,
    scenes = scenes.map { scene -> scene.toJs() }.toTypedArray(),
    isAudioOnly = isAudioOnly,
    thumbnailUrl = thumbnailUrl,
    status = status.name.lowercase(),
    progress = progress?.toDouble(),
)

internal fun toEpisodeMiniPlayerEvent(key: String): EpisodeMiniPlayerUiEvent? = when (key) {
    "open" -> EpisodeMiniPlayerUiEvent.OnClick
    "play_pause" -> EpisodeMiniPlayerUiEvent.OnPlayPauseClick
    "unmute" -> EpisodeMiniPlayerUiEvent.OnUnmuteClick
    "close" -> EpisodeMiniPlayerUiEvent.OnCloseClick
    "undock" -> EpisodeMiniPlayerUiEvent.OnDockedTabClick
    else -> null
}

internal fun EpisodeFilterType.toJsKey(): String = when (this) {
    EpisodeFilterType.OldTestament -> "old_testament"
    EpisodeFilterType.NewTestament -> "new_testament"
    EpisodeFilterType.NotStarted -> "not_started"
    EpisodeFilterType.InProgress -> "in_progress"
    EpisodeFilterType.Completed -> "completed"
    EpisodeFilterType.Downloaded -> "downloaded"
}

internal fun EpisodeFilterGroup.toJsKey(): String = when (this) {
    EpisodeFilterGroup.Testament -> "testament"
    EpisodeFilterGroup.Progress -> "progress"
    EpisodeFilterGroup.Downloads -> "downloads"
}
