package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningVerseModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.selectedOption
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningChapterTitle
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningTimeUseCase
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlin.math.ceil
import kotlin.time.Duration.Companion.minutes

internal class WatchListeningUiStateMapper(
    private val getListeningChapterTitle: GetListeningChapterTitle,
    private val getListeningTime: GetListeningTimeUseCase,
) {
    // Why: the player's state changes on every word read, and the title only with the chapter.
    private val chapterTitles = mutableMapOf<ChapterLocationModel, String>()

    suspend fun map(
        request: WatchListeningRequest,
        listeningState: ChapterListeningStateModel,
        listeningDay: WatchListeningDay,
        versionId: String,
        isOutputReady: Boolean,
        isSpeakerOffered: Boolean,
    ): WatchListeningUiState = when (request) {
        WatchListeningRequest.Loading -> WatchListeningUiState.Loading

        WatchListeningRequest.WaitingForOutput -> WatchListeningUiState.NoOutput(isSpeakerOffered)

        is WatchListeningRequest.Requesting -> createPreparing(request.chapter)

        is WatchListeningRequest.Blocked -> request.reason.toUiState(versionId)

        is WatchListeningRequest.Started -> listeningState.session?.let { session ->
            val finishedChapter = session.finishedChapter
            when {
                finishedChapter != null -> createFinished(
                    session = session,
                    finishedChapter = finishedChapter,
                    listeningDay = listeningDay,
                )

                !session.isPlaying && !isOutputReady -> WatchListeningUiState.NoOutput(isSpeakerOffered)

                else -> session.toUiState(listeningState)
            }
        } ?: createPreparing(request.chapter)
    }

    private suspend fun getTitle(chapter: ChapterLocationModel): String =
        chapterTitles.getOrPut(chapter) { getListeningChapterTitle(chapter) }

    private suspend fun createPreparing(chapter: ChapterLocationModel): WatchListeningUiState =
        WatchListeningUiState.Preparing(getTitle(chapter))

    private suspend fun createFinished(
        session: ListeningSessionModel,
        finishedChapter: ChapterLocationModel,
        listeningDay: WatchListeningDay,
    ): WatchListeningUiState = WatchListeningUiState.Finished(
        title = getTitle(finishedChapter),
        nextTitle = session.segment.chapter
            .takeIf { chapter -> chapter != finishedChapter && session.isPlaying }
            ?.let { chapter -> getTitle(chapter) },
        canMarkAsRead = listeningDay.rowByLastChapter[finishedChapter]?.passage?.isRead == false,
    )

    private suspend fun ListeningSessionModel.toUiState(
        listeningState: ChapterListeningStateModel,
    ): WatchListeningUiState = when (status) {
        ListeningStatusModel.NEXT_LOCKED,
        ListeningStatusModel.LIMIT_REACHED,
        -> WatchListeningUiState.LimitReached(isFreeChapterUsed = true)

        ListeningStatusModel.NEEDS_CONNECTION -> createUnavailable(WatchListeningUnavailableReason.NO_CONNECTION)

        ListeningStatusModel.VERSION_UNAVAILABLE -> createUnavailable(
            WatchListeningUnavailableReason.VERSION_NOT_NARRATED,
        )

        ListeningStatusModel.NARRATION_PAUSED -> createUnavailable(WatchListeningUnavailableReason.NARRATION_PAUSED)

        ListeningStatusModel.AUDIO_UNAVAILABLE,
        ListeningStatusModel.NEEDS_SIGN_IN,
        -> createUnavailable(WatchListeningUnavailableReason.AUDIO_UNAVAILABLE)

        ListeningStatusModel.PREPARING,
        ListeningStatusModel.PLAYING,
        ListeningStatusModel.PAUSED,
        ListeningStatusModel.INTERRUPTED,
        ListeningStatusModel.FINISHED,
        -> verses.getOrNull(verseIndex)?.let { verse ->
            createPlayer(
                verse = verse,
                listeningState = listeningState,
            )
        } ?: createPreparing(segment.chapter)
    }

    private fun ListeningSessionModel.createUnavailable(
        reason: WatchListeningUnavailableReason,
    ): WatchListeningUiState = WatchListeningUiState.Unavailable(
        reason = reason,
        versionId = bibleVersionId,
    )

    private suspend fun ListeningSessionModel.createPlayer(
        verse: ListeningVerseModel,
        listeningState: ChapterListeningStateModel,
    ): WatchListeningUiState = WatchListeningUiState.Player(
        title = getTitle(segment.chapter),
        verseNumber = verse.number,
        lastVerseNumber = verses.last().number,
        verseText = verse.text,
        readRange = wordIndex
            ?.let { index -> verse.words.getOrNull(index)?.target as? ListeningWordTargetModel.Verse }
            ?.range,
        isPlaying = isPlaying,
        remainingMinutes = getRemainingMinutes(listeningState.settings.speed),
        settings = listeningState.settings,
        sleepTimer = listeningState.sleepTimer.selectedOption,
    )

    private fun ListeningSessionModel.getRemainingMinutes(speed: Float): Int {
        val remaining = getListeningTime(
            verses = verses,
            verseIndex = verseIndex,
            verseProgress = verseProgress,
            speed = speed,
        ).remaining
        return ceil(remaining / 1.minutes).toInt().coerceAtLeast(1)
    }

    private fun ChapterListeningBlockReason.toUiState(versionId: String): WatchListeningUiState = when (this) {
        ChapterListeningBlockReason.DAILY_LIMIT_REACHED -> WatchListeningUiState.LimitReached(isFreeChapterUsed = true)

        ChapterListeningBlockReason.PRO_ONLY -> WatchListeningUiState.LimitReached(isFreeChapterUsed = false)

        ChapterListeningBlockReason.VERSION_NOT_ENABLED -> WatchListeningUiState.Unavailable(
            reason = WatchListeningUnavailableReason.VERSION_NOT_NARRATED,
            versionId = versionId,
        )

        ChapterListeningBlockReason.NOT_SIGNED_IN,
        ChapterListeningBlockReason.NARRATION_SWITCHED_OFF,
        -> WatchListeningUiState.Unavailable(
            reason = WatchListeningUnavailableReason.AUDIO_UNAVAILABLE,
            versionId = versionId,
        )
    }
}
