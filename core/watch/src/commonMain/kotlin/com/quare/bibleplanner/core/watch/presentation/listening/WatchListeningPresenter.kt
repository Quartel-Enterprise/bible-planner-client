package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterDirectionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningPermissionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningModeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.listeningSpeedOptions
import com.quare.bibleplanner.core.chapterlistening.domain.model.selectedOption
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.RequestChapterListening
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.model.WatchListeningOriginModel
import com.quare.bibleplanner.core.watch.domain.model.toListeningSegment
import com.quare.bibleplanner.core.watch.domain.repository.WatchProStatusRepository
import com.quare.bibleplanner.core.watch.domain.usecase.IsWatchListeningActive
import com.quare.bibleplanner.core.watch.domain.usecase.MarkDayPassage
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.domain.usecase.WatchListeningOriginHolder
import com.quare.bibleplanner.core.watch.presentation.WatchOutputFlows
import com.quare.bibleplanner.core.watch.presentation.getNextAfter
import com.quare.bibleplanner.core.watch.presentation.trackAutomatically
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/*
 * Why: with no rowIndex it plays the day's reading from the first chapter still to be read, and with one only that
 * chapter. The shared player holds the session, so leaving this screen doesn't stop it, and opening it again on what is
 * already playing starts nothing.
 */
class WatchListeningPresenter internal constructor(
    private val day: PlanDayLocationModel,
    private val rowIndex: Int?,
    private val coroutineScope: CoroutineScope,
    private val controller: ChapterListeningController,
    private val watchAudioOutput: WatchAudioOutput,
    private val isWatchListeningActive: IsWatchListeningActive,
    private val requestChapterListening: RequestChapterListening,
    private val watchListeningUiStateMapper: WatchListeningUiStateMapper,
    private val markDayPassage: MarkDayPassage,
    private val openOnPhone: OpenOnPhone,
    private val trackEvent: TrackEvent,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
    private val watchListeningOriginHolder: WatchListeningOriginHolder,
    watchProStatusRepository: WatchProStatusRepository,
    observeSelectedPlan: ObserveSelectedPlan,
    booksRepository: BooksRepository,
    watchListeningDayMapper: WatchListeningDayMapper,
) {
    val uiState: StateFlow<WatchListeningUiState>
        field = MutableStateFlow<WatchListeningUiState>(WatchListeningUiState.Loading)

    // Why: another screen may cover this one when the player stops, and closing has to wait for its return.
    private val actionChannel = Channel<WatchListeningUiAction>(Channel.BUFFERED)
    val uiAction: Flow<WatchListeningUiAction> = actionChannel.receiveAsFlow()

    private val localState = MutableStateFlow(
        WatchListeningLocalState(
            request = WatchListeningRequest.Loading,
            refusedNext = null,
        ),
    )

    // Why: shared, since several flows of the screen read it and each one would map the whole plan again.
    private val listeningDay: Flow<WatchListeningDay?> = combine(
        observeSelectedPlan(),
        booksRepository.getBooksFlow(),
    ) { plan, books ->
        plan.findDay(day)?.let { planDay ->
            watchListeningDayMapper.map(
                location = day,
                planDay = planDay,
                books = books,
            )
        }
    }.distinctUntilChanged()
        .shareIn(
            scope = coroutineScope,
            started = SharingStarted.WhileSubscribed(),
            replay = 1,
        )

    private val outputFlows = WatchOutputFlows(
        watchAudioOutput = watchAudioOutput,
        coroutineScope = coroutineScope,
    )
    private var startJob: Job? = null
    private var nextChapterJob: Job? = null

    init {
        coroutineScope.launch { observeUiState() }
        coroutineScope.launch { closeWhenStopped() }
        // Why: the player only reads the stored answer, so each time it opens the server renews it.
        coroutineScope.launch { watchProStatusRepository.fetchIsPro() }
        start()
    }

    fun onEvent(event: WatchListeningUiEvent) {
        event.analytics.trackAutomatically(trackEvent)
        when (event) {
            WatchListeningUiEvent.OnConnectHeadphonesClick -> watchAudioOutput.openHeadphoneSettings()
            WatchListeningUiEvent.OnUseSpeakerClick -> watchAudioOutput.openSpeakerPicker()
            WatchListeningUiEvent.OnPlayPauseClick -> togglePlayPause()
            WatchListeningUiEvent.OnPreviousVerseClick -> controller.previousVerse()
            WatchListeningUiEvent.OnNextVerseClick -> controller.nextVerse()
            WatchListeningUiEvent.OnNextChapterClick -> openNextChapter()
            WatchListeningUiEvent.OnOutputClick -> watchAudioOutput.openOutputPicker()
            WatchListeningUiEvent.OnRetryClick -> retry()
            WatchListeningUiEvent.OnSpeedClick -> changeSpeed()
            WatchListeningUiEvent.OnSleepTimerClick -> changeSleepTimer()
            is WatchListeningUiEvent.OnAutoNextToggle -> controller.setAutoNextEnabled(event.isEnabled)
            is WatchListeningUiEvent.OnWordHighlightToggle -> controller.setWordHighlightEnabled(event.isEnabled)
            WatchListeningUiEvent.OnStopClick -> stop()
            WatchListeningUiEvent.OnMarkAsReadClick -> markFinishedAsRead()
            WatchListeningUiEvent.OnDismissClick -> leaveFinishedChapter()
            WatchListeningUiEvent.OnOpenOnPhoneClick -> openProOnPhone()
        }
    }

    private suspend fun observeUiState() {
        combine(
            localState,
            controller.state,
            listeningDay.filterNotNull(),
            getSelectedVersionId(),
            outputFlows.output,
        ) { localState, listeningState, listeningDay, versionId, output ->
            watchListeningUiStateMapper.map(
                localState = localState,
                listeningState = listeningState,
                listeningDay = listeningDay,
                versionId = versionId,
                isOutputReady = output.isReady,
                isSpeakerOffered = watchAudioOutput.isSpeakerOffered,
                outputDevice = output.device,
                nextChapter = listeningState.session?.let { session -> findNextChapterOrNull(session) },
            )
        }.collect { state -> uiState.value = state }
    }

    // Why: the notification, the headset and the sign-out stop the player too, not only this screen.
    private suspend fun closeWhenStopped() {
        localState.first { state -> state.request is WatchListeningRequest.Started }
        controller.state
            .map { state -> state.session != null }
            .distinctUntilChanged()
            .dropWhile { hasSession -> !hasSession }
            .first { hasSession -> !hasSession }
        nextChapterJob?.cancel()
        actionChannel.send(WatchListeningUiAction.Close)
    }

    private fun start() {
        startJob?.cancel()
        startJob = coroutineScope.launch {
            val currentDay = listeningDay.first()
            val rowSegment = rowIndex?.let { index ->
                currentDay
                    ?.rows
                    ?.getOrNull(index)
                    ?.passage
                    ?.toListeningSegment()
            }
            val chapter = if (rowIndex == null) {
                currentDay?.let { day -> findLockedChapter(day) ?: day.firstUnreadChapter }
            } else {
                rowSegment?.chapter
            }
            if (currentDay == null || chapter == null) {
                actionChannel.send(WatchListeningUiAction.Close)
            } else {
                requestAndPlay(
                    currentDay = currentDay,
                    chapter = chapter,
                    rowSegment = rowSegment,
                )
            }
        }
    }

    // Why: the reading stopped before this chapter, so it goes on from there instead of repeating what was heard.
    private fun findLockedChapter(currentDay: WatchListeningDay): ChapterLocationModel? = controller.state.value.session
        ?.takeIf { session -> session.day?.location == day && session.status == ListeningStatusModel.NEXT_LOCKED }
        ?.lockedSegment
        ?.chapter
        ?.takeIf { chapter -> currentDay.listeningDay.segments.any { segment -> segment.chapter == chapter } }

    /*
     * Why: the headphones come before the permission, which spends the free chapter of the day: someone who gives up
     * looking for them still has it.
     */
    private suspend fun requestAndPlay(
        currentDay: WatchListeningDay,
        chapter: ChapterLocationModel,
        rowSegment: ListeningSegmentModel?,
    ) {
        val isActive = isWatchListeningActive(
            day = day,
            segment = rowSegment,
        )
        if (!isActive) {
            setRequest(WatchListeningRequest.WaitingForOutput)
            outputFlows.isReady.first { isReady -> isReady }
            setRequest(WatchListeningRequest.Requesting(chapter))
            val permission = requestChapterListening(chapter)
            if (permission is ChapterListeningPermissionModel.Blocked) {
                setRequest(WatchListeningRequest.Blocked(permission.reason))
                return
            }
            play(
                currentDay = currentDay,
                chapter = chapter,
                rowSegment = rowSegment,
            )
        }
        setRequest(WatchListeningRequest.Started(chapter))
    }

    private fun play(
        currentDay: WatchListeningDay,
        chapter: ChapterLocationModel,
        rowSegment: ListeningSegmentModel?,
    ) {
        if (rowIndex == null || rowSegment == null) {
            controller.startDayReading(
                day = currentDay.listeningDay,
                chapter = chapter,
            )
        } else {
            watchListeningOriginHolder.set(
                WatchListeningOriginModel(
                    day = day,
                    rowIndex = rowIndex,
                    segment = rowSegment,
                ),
            )
            controller.startSegment(
                segment = rowSegment,
                shouldForceCanonOrder = false,
            )
        }
    }

    private fun togglePlayPause() {
        val isPlaying = controller.state.value.session
            ?.isPlaying ?: return
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_CONTROL_CLICKED,
            params = mapOf(
                AnalyticsParams.CONTROL to if (isPlaying) PAUSE_CONTROL else RESUME_CONTROL,
                AnalyticsParams.SURFACE to PLAYER_SURFACE,
            ),
        )
        controller.togglePlayPause()
    }

    /*
     * Why: as on the phone, the server is asked before moving, so a chapter that turns out locked leaves this one alone. A
     * paused player goes on to play too: the phone only looks ahead there, which leaves a chapter that isn't loaded, and the
     * watch has no screen to unlock it from.
     */
    private fun openNextChapter() {
        nextChapterJob?.cancel()
        nextChapterJob = coroutineScope.launch {
            val session = controller.state.value.session ?: return@launch
            val chapter = findNextChapterOrNull(session) ?: return@launch
            val permission = requestChapterListening(chapter)
            if (permission is ChapterListeningPermissionModel.Blocked) {
                setRefusedNext(
                    WatchRefusedNextChapterModel(
                        playingSegment = session.segment,
                        reason = permission.reason,
                    ),
                )
                return@launch
            }
            controller.moveToAdjacentChapter(
                direction = ChapterDirectionModel.NEXT,
                chapter = chapter,
                shouldPlay = true,
            )
        }
    }

    // Why: the player finds the chapter, so the one shown as next is the one it plays. One opened by itself has no next.
    private suspend fun findNextChapterOrNull(session: ListeningSessionModel): ChapterLocationModel? = session
        .takeIf { it.mode == ListeningModeModel.DAY_READING && it.day != null }
        ?.let { controller.getAdjacentChapter(ChapterDirectionModel.NEXT) }

    /*
     * Why: before the player has a session, the request is what failed. A refused next chapter leaves the one playing alone,
     * so trying again goes back to it.
     */
    private fun retry() {
        val state = localState.value
        when {
            state.request is WatchListeningRequest.Blocked -> start()
            state.refusedNext?.isOver(controller.state.value.session) == true -> setRefusedNext(null)
            else -> controller.togglePlayPause()
        }
    }

    // Why: a next chapter still being asked about must not start after the player was stopped.
    private fun stop() {
        nextChapterJob?.cancel()
        controller.stop()
    }

    private fun setRequest(request: WatchListeningRequest) {
        localState.update { state -> state.copy(request = request) }
    }

    private fun setRefusedNext(refusedNext: WatchRefusedNextChapterModel?) {
        localState.update { state -> state.copy(refusedNext = refusedNext) }
    }

    private fun changeSpeed() {
        val speed = listeningSpeedOptions.getNextAfter(controller.state.value.settings.speed)
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_SPEED_CHANGED,
            params = mapOf(AnalyticsParams.SPEED to speed.toDouble()),
        )
        controller.setSpeed(speed)
    }

    private fun changeSleepTimer() {
        val option = ListeningSleepTimerOption.entries.getNextAfter(controller.state.value.sleepTimer.selectedOption)
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_SLEEP_TIMER_SET,
            params = mapOf(AnalyticsParams.OPTION to option.key),
        )
        controller.setSleepTimer(option)
    }

    private fun markFinishedAsRead() {
        val finishedChapter = controller.state.value.session
            ?.finishedChapter ?: return
        coroutineScope.launch {
            val row = listeningDay.first()?.rowByLastChapter?.get(finishedChapter) ?: return@launch
            val isDayCompleted = markDayPassage(
                day = day,
                row = row,
                isRead = true,
                source = SOURCE_VALUE,
            )
            if (isDayCompleted) {
                actionChannel.send(
                    WatchListeningUiAction.ShowDayComplete(
                        day = day,
                        hasMoreToPlay = hasMoreToPlay(),
                    ),
                )
            }
            leaveFinishedChapter()
        }
    }

    private fun hasMoreToPlay(): Boolean {
        val status = controller.state.value.session
            ?.status ?: return false
        return status != ListeningStatusModel.FINISHED && status != ListeningStatusModel.NEXT_LOCKED
    }

    // Why: with nothing else to play there is no player to go back to.
    private fun leaveFinishedChapter() {
        if (controller.state.value.session
                ?.status == ListeningStatusModel.FINISHED
        ) {
            stop()
        } else {
            controller.dismissFinishOffer()
        }
    }

    private fun openProOnPhone() {
        coroutineScope.launch {
            actionChannel.send(
                WatchListeningUiAction.ShowOpenOnPhoneResult(result = openOnPhone(PhoneDestination.PRO)),
            )
        }
    }

    private companion object {
        const val SOURCE_VALUE = "watch_listening"
        const val PAUSE_CONTROL = "pause"
        const val RESUME_CONTROL = "resume"
    }
}
