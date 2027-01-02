package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterDirectionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

// Plays at once what it is asked to start, as the shared player does with a chapter already on the watch.
internal class FakeWatchListeningController(
    session: ListeningSessionModel?,
) : ChapterListeningController {
    override val isSupported: Boolean = true
    override val state = MutableStateFlow<ChapterListeningStateModel>(listeningState(session))
    override val events: Flow<ChapterListeningEventModel> = emptyFlow()

    // The shared player only has a session a moment after it is asked to start.
    var isSessionHeldBack = false
    var adjacentChapter: ChapterLocationModel? = null
    val chapterMoves = mutableListOf<ChapterMove>()
    val startedSegments = mutableListOf<ListeningSegmentModel>()
    val startedDayReadings = mutableListOf<Pair<ListeningDayModel, ChapterLocationModel>>()
    var playPauseToggles = 0
        private set
    var nextVerseCalls = 0
        private set
    var previousVerseCalls = 0
        private set
    var stops = 0
        private set
    var dismissedFinishOffers = 0
        private set

    override fun startSegment(
        segment: ListeningSegmentModel,
        shouldForceCanonOrder: Boolean,
    ) {
        startedSegments += segment
        play(
            segment = segment,
            day = null,
        )
    }

    override fun startDayReading(
        day: ListeningDayModel,
        chapter: ChapterLocationModel,
    ) {
        startedDayReadings += day to chapter
        play(
            segment = day.segments.first { segment -> segment.chapter == chapter },
            day = day,
        )
    }

    override fun togglePlayPause() {
        playPauseToggles++
        updateSession { session ->
            session.copy(
                status = if (session.isPlaying) ListeningStatusModel.PAUSED else ListeningStatusModel.PLAYING,
            )
        }
    }

    override fun nextVerse() {
        nextVerseCalls++
    }

    override fun previousVerse() {
        previousVerseCalls++
    }

    override fun stop() {
        stops++
        state.update { current -> current.copy(session = null) }
    }

    override fun setSpeed(speed: Float) {
        updateSettings { settings -> settings.copy(speed = speed) }
    }

    override fun setSleepTimer(option: ListeningSleepTimerOption) {
        state.update { current -> current.copy(sleepTimer = option.toSleepTimer()) }
    }

    override fun setAutoNextEnabled(isEnabled: Boolean) {
        updateSettings { settings -> settings.copy(isAutoNextEnabled = isEnabled) }
    }

    override fun setWordHighlightEnabled(isEnabled: Boolean) {
        updateSettings { settings -> settings.copy(isWordHighlightEnabled = isEnabled) }
    }

    override fun dismissFinishOffer() {
        dismissedFinishOffers++
        updateSession { session -> session.copy(finishedChapter = null) }
    }

    override fun followReader(chapter: ChapterLocationModel): Unit = error("unused")

    override fun continueLockedChapter(): Unit = error("unused")

    override fun skipToVerse(verseIndex: Int): Unit = error("unused")

    override fun skipBy(offset: Duration): Unit = error("unused")

    override fun nextChapter(): Unit = error("unused")

    override fun previousChapter(): Unit = error("unused")

    override fun moveToAdjacentChapter(
        direction: ChapterDirectionModel,
        chapter: ChapterLocationModel,
        shouldPlay: Boolean,
    ) {
        chapterMoves += ChapterMove(
            direction = direction,
            chapter = chapter,
            shouldPlay = shouldPlay,
        )
    }

    override suspend fun getAdjacentChapter(direction: ChapterDirectionModel): ChapterLocationModel? = adjacentChapter

    fun setSession(session: ListeningSessionModel?) {
        state.update { current -> current.copy(session = session) }
    }

    fun updateSession(transform: (ListeningSessionModel) -> ListeningSessionModel) {
        state.update { current -> current.copy(session = current.session?.let(transform)) }
    }

    data class ChapterMove(
        val direction: ChapterDirectionModel,
        val chapter: ChapterLocationModel,
        val shouldPlay: Boolean,
    )

    private fun play(
        segment: ListeningSegmentModel,
        day: ListeningDayModel?,
    ) {
        if (isSessionHeldBack) return
        setSession(
            listeningSession(
                chapter = segment.chapter,
                status = ListeningStatusModel.PLAYING,
                day = day,
            ).copy(segment = segment),
        )
    }

    private fun updateSettings(transform: (ChapterListeningSettingsModel) -> ChapterListeningSettingsModel) {
        state.update { current -> current.copy(settings = transform(current.settings)) }
    }

    private fun ListeningSleepTimerOption.toSleepTimer(): ListeningSleepTimerModel = when (this) {
        ListeningSleepTimerOption.OFF -> ListeningSleepTimerModel.Off

        ListeningSleepTimerOption.FIFTEEN_MINUTES -> ListeningSleepTimerModel.Countdown(
            option = this,
            remaining = 15.minutes,
        )

        ListeningSleepTimerOption.THIRTY_MINUTES -> ListeningSleepTimerModel.Countdown(
            option = this,
            remaining = 30.minutes,
        )

        ListeningSleepTimerOption.END_OF_CHAPTER -> ListeningSleepTimerModel.EndOfChapter
    }
}
