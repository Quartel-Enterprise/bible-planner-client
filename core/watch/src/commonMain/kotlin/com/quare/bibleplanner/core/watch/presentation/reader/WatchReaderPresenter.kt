package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.domain.model.toChapterNumber
import com.quare.bibleplanner.core.watch.domain.model.toListeningSegment
import com.quare.bibleplanner.core.watch.domain.usecase.IsWatchListeningActive
import com.quare.bibleplanner.core.watch.domain.usecase.MarkDayPassage
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import com.quare.bibleplanner.core.watch.presentation.trackAutomatically
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

/*
 * Why: with no rowIndex it opens the first chapter of the day still to be read, and stays on it once it is marked: a
 * text that changed under the person's finger would lose the place they were at.
 */
class WatchReaderPresenter internal constructor(
    private val day: PlanDayLocationModel,
    private val rowIndex: Int?,
    private val coroutineScope: CoroutineScope,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
    private val watchChapterTextLoader: WatchChapterTextLoader,
    private val markDayPassage: MarkDayPassage,
    private val isWatchListeningActive: IsWatchListeningActive,
    private val trackEvent: TrackEvent,
    private val observeSelectedPlan: ObserveSelectedPlan,
    booksRepository: BooksRepository,
    watchDayPassagesMapper: WatchDayPassagesMapper,
) {
    val uiState: StateFlow<WatchReaderUiState>
        field = MutableStateFlow<WatchReaderUiState>(WatchReaderUiState.Loading)

    // Why: the plan may change while another screen covers this one, which then closes once it is back.
    private val actionChannel = Channel<WatchReaderUiAction>(Channel.BUFFERED)
    val uiAction: Flow<WatchReaderUiAction> = actionChannel.receiveAsFlow()

    // Why: shared, since every flow of the screen reads the rows and each one would compute the whole plan again.
    private val dayRows: Flow<List<WatchDayPassageModel>> = combine(
        observeSelectedPlan().mapNotNull { plan -> plan.findDay(day) },
        booksRepository.getBooksFlow(),
    ) { planDay, books ->
        watchDayPassagesMapper.map(
            planDay = planDay,
            books = books,
        )
    }.distinctUntilChanged()
        .shareIn(
            scope = coroutineScope,
            started = SharingStarted.WhileSubscribed(),
            replay = 1,
        )

    init {
        closeWithoutDay()
        openChapter()
    }

    fun onEvent(event: WatchReaderUiEvent) {
        event.analytics.trackAutomatically(trackEvent)
        when (event) {
            WatchReaderUiEvent.OnReadToggle -> toggleRead()
            WatchReaderUiEvent.OnListenClick -> openListening()
            WatchReaderUiEvent.OnNextClick -> openNext()
            WatchReaderUiEvent.OnRetryClick -> retry()
            WatchReaderUiEvent.OnVersionClick -> openVersions()
        }
    }

    // Why: another plan was selected, here or on the phone, and this day would never be drawn again.
    private fun closeWithoutDay() {
        coroutineScope.launch {
            observeSelectedPlan()
                .filter { plan -> plan.findDay(day) == null }
                .collect { actionChannel.send(WatchReaderUiAction.Close) }
        }
    }

    private fun openChapter() {
        coroutineScope.launch {
            val index = rowIndex ?: findFirstUnreadIndex()
            launch { closeWithoutRow(index) }
            launch { watchChapterTextLoader.downloadMissingText(observeChapterRef(index)) }
            observeChapter(index)
        }
    }

    // Why: a reader restored after its day lost chapters has nothing to show, and would stay loading.
    private suspend fun closeWithoutRow(index: Int) {
        dayRows.first { rows -> rows.getOrNull(index) == null }
        actionChannel.send(WatchReaderUiAction.Close)
    }

    private suspend fun findFirstUnreadIndex(): Int = dayRows
        .first()
        .indexOfFirst { row -> !row.passage.isRead }
        .coerceAtLeast(0)

    private suspend fun observeChapter(index: Int) {
        combine(
            dayRows,
            watchChapterTextLoader.observeVerses(observeChapterRef(index)),
            watchChapterTextLoader.missingTextContent,
        ) { rows, (chapter, verses), missingTextContent ->
            rows.getOrNull(index)?.let { row ->
                val shownVerses = verses.filterPassage(row)
                WatchReaderUiState.Loaded(
                    passage = row.passage,
                    versionId = chapter.bibleVersionId,
                    position = index + 1,
                    totalPassages = rows.size,
                    nextPassage = rows.getOrNull(index + 1)?.passage,
                    content = if (shownVerses.isEmpty()) {
                        missingTextContent
                    } else {
                        WatchReaderContent.Verses(shownVerses)
                    },
                )
            }
        }.collect { state -> if (state != null) uiState.value = state }
    }

    private fun observeChapterRef(index: Int): Flow<ChapterRef> = combine(
        dayRows.mapNotNull { rows -> rows.getOrNull(index) },
        getSelectedVersionId(),
    ) { row, versionId ->
        ChapterRef(
            bibleVersionId = versionId,
            bookId = row.passage.bookId,
            chapterNumber = row.chapterNumber,
        )
    }.distinctUntilChanged()

    /*
     * Why: a plan may split a long chapter over two days, and each one shows only its verses. A passage over two
     * chapters keeps only its start on the first and only its end on the last. A range the chapter has none of is a
     * mistake of the plan, and the whole chapter is better than a text that never comes.
     */
    private fun List<WatchVerseModel>.filterPassage(row: WatchDayPassageModel): List<WatchVerseModel> {
        val chapter = row.passage.chapters.singleOrNull()
        val startVerse = chapter?.startVerse
        val endVerse = chapter?.endVerse
        return if (startVerse == null && endVerse == null) {
            this
        } else {
            filter { verse ->
                verse.number >= (startVerse ?: verse.number) && verse.number <= (endVerse ?: verse.number)
            }.ifEmpty { this }
        }
    }

    private fun retry() {
        val state = uiState.value as? WatchReaderUiState.Loaded ?: return
        trackEvent(
            name = AnalyticsEventNames.READ_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to READER_SOURCE),
        )
        coroutineScope.launch { watchChapterTextLoader.download(observeChapterRef(state.position - 1).first()) }
    }

    private fun toggleRead() {
        val state = uiState.value as? WatchReaderUiState.Loaded ?: return
        coroutineScope.launch {
            // Why: the shared rows answer at once, and MarkDayPassage itself survives the reader being swiped away.
            val row = dayRows.first().getOrNull(state.position - 1) ?: return@launch
            val isDayCompleted = markDayPassage(
                day = day,
                row = row,
                isRead = !state.passage.isRead,
                source = READER_SOURCE,
            )
            if (isDayCompleted) actionChannel.send(WatchReaderUiAction.ShowDayComplete(day))
        }
    }

    private fun openListening() {
        val state = uiState.value as? WatchReaderUiState.Loaded ?: return
        val isActive = isWatchListeningActive(
            day = day,
            segment = state.passage.toListeningSegment(),
        )
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_ENTRY_CLICKED,
            params = mapOf(
                AnalyticsParams.SOURCE to READER_SOURCE,
                AnalyticsParams.IS_ACTIVE to isActive,
            ),
        )
        coroutineScope.launch {
            actionChannel.send(
                WatchReaderUiAction.OpenListening(
                    day = day,
                    rowIndex = state.position - 1,
                ),
            )
        }
    }

    private fun openVersions() {
        coroutineScope.launch { actionChannel.send(WatchReaderUiAction.OpenVersions) }
    }

    private fun openNext() {
        val state = uiState.value as? WatchReaderUiState.Loaded ?: return
        val nextPassage = state.nextPassage ?: return
        trackEvent(
            name = AnalyticsEventNames.READING_SUGGESTION_CLICKED,
            params = mapOf(
                AnalyticsParams.DIRECTION to NEXT_DIRECTION,
                AnalyticsParams.BOOK_ID to nextPassage.bookId.name.lowercase(),
                AnalyticsParams.CHAPTER_NUMBER to nextPassage.toChapterNumber(),
                AnalyticsParams.SOURCE to READER_SOURCE,
            ),
        )
        coroutineScope.launch {
            actionChannel.send(
                WatchReaderUiAction.OpenReader(
                    day = day,
                    rowIndex = state.position,
                ),
            )
        }
    }

    private companion object {
        const val NEXT_DIRECTION = "next"
    }
}
