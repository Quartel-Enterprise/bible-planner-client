package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.toClockText
import kotlin.time.Duration.Companion.seconds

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
    )

    is EpisodesUiState.Loaded -> JsEpisodesState(
        status = "loaded",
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
        searchCorrection = searchCorrection?.toJs(),
        isSearchEmpty = isSearchEmpty,
        hasFailedSeries = hasFailedSeries,
        voiceSearch = voiceSearch.toJsKey(),
        voiceTranscript = voiceSearch.toJsTranscript(),
        microphonePicker = microphonePicker?.toJs(),
    )
}

private fun createEmptyEpisodesState(status: String): JsEpisodesState = JsEpisodesState(
    status = status,
    searchQuery = "",
    continueListening = null,
    groups = emptyArray(),
    searchEpisodes = emptyArray(),
    searchNotice = null,
    searchCorrection = null,
    isSearchEmpty = false,
    hasFailedSeries = false,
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
    kind = kind.toJsKey(),
    isLocked = isLocked,
    isFinished = isFinished,
)

private fun EpisodeBookGroupUiModel.toJs(): JsEpisodeBookGroup = JsEpisodeBookGroup(
    key = group.key,
    books = books
        .map { book ->
            JsEpisodeBook(
                bookId = book.bookId.name,
                name = book.name,
                coverUrl = book.coverUrl,
                listenedCount = book.listenedCount,
                episodeCount = book.episodeCount,
                percent = book.percent,
                isCompleted = book.isCompleted,
                isComingSoon = book.isComingSoon,
            )
        }.toTypedArray(),
)

internal fun EpisodeSeriesUiState.toJs(): JsEpisodeSeriesState = when (this) {
    EpisodeSeriesUiState.Loading -> JsEpisodeSeriesState(
        status = "loading",
        series = null,
    )

    EpisodeSeriesUiState.NotPublished -> JsEpisodeSeriesState(
        status = "not_published",
        series = null,
    )

    is EpisodeSeriesUiState.Failed -> JsEpisodeSeriesState(
        status = if (isAppCheckRejected) APP_CHECK_FAILED_STATUS else "failed",
        series = null,
    )

    is EpisodeSeriesUiState.Loaded -> JsEpisodeSeriesState(
        status = "loaded",
        series = JsEpisodeSeries(
            bookId = bookId.name,
            bookName = bookName,
            coverUrl = coverUrl,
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
        coverUrl = coverUrl,
        episodeCount = episodeCount,
        listenedCount = listenedCount,
        percent = percent,
        isCompleted = isCompleted,
        continueAction = continueAction?.toJs(),
    )
}

private fun createEmptySectionState(status: String): JsBookEpisodesSectionState = JsBookEpisodesSectionState(
    status = status,
    coverUrl = null,
    episodeCount = 0,
    listenedCount = 0,
    percent = 0,
    isCompleted = false,
    continueAction = null,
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
    artworkUrl = artwork?.imageUrl,
    status = status.name.lowercase(),
    progress = progress?.toDouble(),
    remainingText = remainingSeconds.seconds.toClockText(),
)

internal fun toEpisodeMiniPlayerEvent(key: String): EpisodeMiniPlayerUiEvent? = when (key) {
    "open" -> EpisodeMiniPlayerUiEvent.OnClick
    "play_pause" -> EpisodeMiniPlayerUiEvent.OnPlayPauseClick
    "skip_forward" -> EpisodeMiniPlayerUiEvent.OnSkipForwardClick
    "close" -> EpisodeMiniPlayerUiEvent.OnCloseClick
    else -> null
}
