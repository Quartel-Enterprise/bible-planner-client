package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerUiAction
import com.quare.bibleplanner.feature.read.presentation.listening.miniplayer.ListeningMiniPlayerUiState
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningEntrySource
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningMiniPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningSkipKey
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiState
import com.quare.bibleplanner.windows.bridge.screen.reader.ChapterLinkState

// Why: the same for every state, which comes with each step of the voice.
private val skipKeys: List<SkipKeyState> = ListeningSkipKey.entries.map { skipKey ->
    SkipKeyState(
        key = skipKey.key,
        seconds = skipKey.seconds,
    )
}

internal class ListeningMapper {
    fun mapMiniPlayer(state: ListeningMiniPlayerUiState): MiniPlayerState = MiniPlayerState(
        session = state.player?.let(::mapSession),
    )

    fun mapMiniPlayerEvent(event: MiniPlayerEvent): ListeningMiniPlayerUiEvent = when (event) {
        MiniPlayerEvent.Open -> ReadListeningUiEvent.OnMiniPlayerClick
        MiniPlayerEvent.PlayPause -> ReadListeningUiEvent.OnPlayPauseClick
        MiniPlayerEvent.NextVerse -> ReadListeningUiEvent.OnNextVerseClick
        MiniPlayerEvent.Solve -> ReadListeningUiEvent.OnUnavailableActionClick
        MiniPlayerEvent.Unlock -> ReadListeningUiEvent.OnUnlockNextClick
        MiniPlayerEvent.Close -> ReadListeningUiEvent.OnCloseClick
    }

    fun mapMiniPlayerAction(action: ListeningMiniPlayerUiAction): MiniPlayerAction = when (action) {
        ListeningMiniPlayerUiAction.ShowSleepTimerEnded -> MiniPlayerAction.SleepTimerEnded
    }

    fun mapPlayer(state: ChapterListeningPlayerUiState): PlayerState = PlayerState(
        session = state.player?.let(::mapSession),
        previous = state.previousChapter?.let(::mapChapter),
        next = state.nextChapter?.let(::mapChapter),
        speed = state.speed,
        speeds = state.speedOptions,
        sleepTimer = SleepTimerState(
            option = state.sleepTimer.selectedOption,
            remaining = state.sleepTimer.remainingClockText,
        ),
        isAutoNextOn = state.isAutoNextEnabled,
        isWordHighlightOn = state.isWordHighlightEnabled,
        canSkip = state.player?.canSkip == true,
        skipKeys = skipKeys,
    )

    fun mapPlayerEvent(event: PlayerEvent): ChapterListeningPlayerUiEvent = when (event) {
        PlayerEvent.PlayPause -> ChapterListeningPlayerUiEvent.OnPlayPauseClick

        PlayerEvent.PreviousVerse -> ChapterListeningPlayerUiEvent.OnPreviousVerseClick

        PlayerEvent.NextVerse -> ChapterListeningPlayerUiEvent.OnNextVerseClick

        PlayerEvent.PreviousChapter -> ChapterListeningPlayerUiEvent.OnPreviousChapterClick

        PlayerEvent.NextChapter -> ChapterListeningPlayerUiEvent.OnNextChapterClick

        is PlayerEvent.Seek -> ChapterListeningPlayerUiEvent.OnSeek(event.fraction)

        is PlayerEvent.SkipBy -> ChapterListeningPlayerUiEvent.OnSkipBy(
            seconds = event.seconds,
            isRepeat = event.isRepeat,
        )

        is PlayerEvent.SetSpeed -> ChapterListeningPlayerUiEvent.OnSpeedClick(event.speed)

        is PlayerEvent.SetSleepTimer -> ChapterListeningPlayerUiEvent.OnSleepTimerClick(event.option)

        is PlayerEvent.SetAutoNext -> ChapterListeningPlayerUiEvent.OnAutoNextToggle(event.isOn)

        is PlayerEvent.SetWordHighlight -> ChapterListeningPlayerUiEvent.OnWordHighlightToggle(event.isOn)

        PlayerEvent.Solve -> ChapterListeningPlayerUiEvent.OnUnavailableActionClick

        PlayerEvent.Unlock -> ChapterListeningPlayerUiEvent.OnUnlockClick

        PlayerEvent.Back -> ChapterListeningPlayerUiEvent.OnDismiss
    }

    fun mapReader(state: ReadListeningUiState): ReaderListeningState = ReaderListeningState(
        isAvailable = state.isAvailable,
        session = state.miniPlayer?.let(::mapSession),
        finishedChapter = state.finishOffer?.chapter?.let(::mapChapter),
        playingChapter = state.finishOffer?.playingChapter?.let(::mapChapter),
    )

    fun mapReaderEvent(event: ReaderListeningEvent): ReadListeningUiEvent = when (event) {
        is ReaderListeningEvent.Listen -> ReadListeningUiEvent.OnListenClick(
            chapter = ChapterLocationModel(
                bookId = event.bookId,
                chapterNumber = event.chapterNumber,
            ),
            source = ListeningEntrySource.HEADER,
        )

        ReaderListeningEvent.DismissFinished -> ReadListeningUiEvent.OnFinishOfferDismissClick
    }

    private fun mapSession(player: ListeningPlayerUiModel): ListeningSessionState = ListeningSessionState(
        bookId = player.chapter.bookId.name,
        chapterNumber = player.chapter.chapterNumber,
        verseNumber = player.verseNumber,
        verseText = player.verseText,
        word = player.spokenWordSpan?.let { span ->
            ListeningWordState(
                target = span.target,
                start = span.start,
                end = span.endExclusive,
            )
        },
        verseIndex = player.verseIndex,
        verseCount = player.verseCount,
        status = player.status,
        progress = player.progress,
        elapsed = player.elapsedClockText,
        remaining = player.remainingClockText,
        total = player.totalClockText,
        versionId = player.bibleVersionId,
        version = player.versionAbbreviation,
        day = player.dayProgress?.let { day ->
            ListeningDayState(
                chapter = day.currentIndex + 1,
                chapterCount = day.chapters.size,
            )
        },
        lockedChapter = player.lockedChapter?.let(::mapChapter),
    )

    private fun mapChapter(chapter: ChapterLocationModel): ChapterLinkState = ChapterLinkState(
        bookId = chapter.bookId.name,
        chapterNumber = chapter.chapterNumber,
    )
}
