package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningBlockReason
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningModeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningTimeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningVerseModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.selectedOption
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningChapterTitle
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningTimeUseCase
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import kotlin.math.ceil
import kotlin.time.Duration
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
        outputDevice: WatchAudioDeviceModel?,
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

                else -> session.toUiState(
                    listeningState = listeningState,
                    outputDevice = outputDevice,
                )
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
        outputDevice: WatchAudioDeviceModel?,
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
                outputDevice = outputDevice,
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
        outputDevice: WatchAudioDeviceModel?,
    ): WatchListeningUiState {
        val time = getListeningTime(
            verses = verses,
            verseIndex = verseIndex,
            verseProgress = verseProgress,
            speed = listeningState.settings.speed,
        )
        return WatchListeningUiState.Player(
            title = getTitle(segment.chapter),
            verseNumber = verse.number,
            lastVerseNumber = verses.last().number,
            verseText = verse.text,
            readRange = wordIndex
                ?.let { index -> verse.words.getOrNull(index)?.target as? ListeningWordTargetModel.Verse }
                ?.range,
            isPlaying = isPlaying,
            remainingMinutes = ceil(time.remaining / 1.minutes).toInt().coerceAtLeast(1),
            progress = time.calculateProgress(),
            nextTitle = findNextChapterOrNull()?.let { chapter -> getTitle(chapter) },
            outputDevice = outputDevice,
            settings = listeningState.settings,
            sleepTimer = listeningState.sleepTimer.selectedOption,
        )
    }

    /*
     * Why: in whole hundredths, so the screen isn't drawn again on every tick of the player. Both times were already rounded
     * by the speed, so an exact half may come out a hair under it, and the tolerance keeps it from losing a hundredth.
     */
    private fun ListeningTimeModel.calculateProgress(): Float = if (total > Duration.ZERO) {
        (elapsed / total * PROGRESS_STEPS + ROUNDING_TOLERANCE).toInt() / PROGRESS_STEPS
    } else {
        0f
    }

    private fun ListeningSessionModel.findNextChapterOrNull(): ChapterLocationModel? = day
        ?.takeIf { mode == ListeningModeModel.DAY_READING }
        ?.segments
        ?.let { segments ->
            segments
                .indexOf(segment)
                .takeIf { index -> index >= 0 }
                ?.let { index -> segments.getOrNull(index + 1) }
        }
        ?.chapter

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

    private companion object {
        const val PROGRESS_STEPS = 100f
        const val ROUNDING_TOLERANCE = 0.0001
    }
}
