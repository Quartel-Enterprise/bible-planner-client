package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapter
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.domain.usecase.IsWatchListeningActive
import com.quare.bibleplanner.core.watch.domain.usecase.MarkDayPassage
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveChapterVerses
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import software.quare.connectivity.NetworkConnectivityObserver

/*
 * Why: with no rowIndex it opens the first chapter of the day still to be read, and stays on it once it is marked: a
 * text that changed under the person's finger would lose the place they were at.
 */
class WatchReaderPresenter internal constructor(
    private val day: PlanDayLocationModel,
    private val rowIndex: Int?,
    private val coroutineScope: CoroutineScope,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
    private val observeChapterVerses: ObserveChapterVerses,
    private val downloadChapter: DownloadChapter,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val markDayPassage: MarkDayPassage,
    private val isWatchListeningActive: IsWatchListeningActive,
    private val trackEvent: TrackEvent,
    observeWatchPlan: ObserveWatchPlan,
    booksRepository: BooksRepository,
    watchDayPassagesMapper: WatchDayPassagesMapper,
) {
    val uiState: StateFlow<WatchReaderUiState>
        field = MutableStateFlow<WatchReaderUiState>(WatchReaderUiState.Loading)

    val uiAction: SharedFlow<WatchReaderUiAction>
        field = MutableSharedFlow<WatchReaderUiAction>(extraBufferCapacity = 1)

    // Why: what to show while the chapter's text isn't on the watch.
    private val missingTextContent = MutableStateFlow<WatchReaderContent>(WatchReaderContent.Downloading)
    private val dayRows: Flow<List<WatchDayPassageModel>> = combine(
        observeWatchPlan().mapNotNull { plan -> plan.findDay(day) },
        booksRepository.getBooksFlow(),
    ) { planDay, books ->
        watchDayPassagesMapper.map(
            planDay = planDay,
            books = books,
        )
    }.distinctUntilChanged()

    init {
        openChapter()
    }

    fun onEvent(event: WatchReaderUiEvent) {
        when (event) {
            WatchReaderUiEvent.OnReadToggle -> toggleRead()
            WatchReaderUiEvent.OnListenClick -> openListening()
            WatchReaderUiEvent.OnNextClick -> openNext()
            WatchReaderUiEvent.OnRetryClick -> retry()
        }
    }

    private fun openChapter() {
        coroutineScope.launch {
            val index = rowIndex ?: findFirstUnreadIndex()
            launch { downloadWhenOnline(index) }
            observeChapter(index)
        }
    }

    private suspend fun findFirstUnreadIndex(): Int = dayRows
        .first()
        .indexOfFirst { row -> !row.passage.isRead }
        .coerceAtLeast(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun observeChapter(index: Int) {
        combine(
            dayRows,
            observeChapterRef(index).flatMapLatest { chapter ->
                observeChapterVerses(chapter).map { verses -> chapter to verses }
            },
            missingTextContent,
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

    // Why: a plan may split a long chapter over two days, and each one shows only its verses.
    private fun List<WatchVerseModel>.filterPassage(row: WatchDayPassageModel): List<WatchVerseModel> {
        val chapter = row.passage.chapters.singleOrNull()
        val startVerse = chapter?.startVerse
        val endVerse = chapter?.endVerse
        return if (startVerse == null || endVerse == null) {
            this
        } else {
            filter { verse -> verse.number in startVerse..endVerse }
        }
    }

    // Why: the connection coming back downloads the chapter by itself, with no tap on "Try again".
    private suspend fun downloadWhenOnline(index: Int) {
        combine(
            observeChapterRef(index),
            networkConnectivityObserver.observe(),
        ) { chapter, isOnline -> chapter to isOnline }
            .collectLatest { (chapter, isOnline) ->
                if (isOnline) {
                    download(chapter)
                } else {
                    missingTextContent.value = WatchReaderContent.NoConnection
                }
            }
    }

    private suspend fun download(chapter: ChapterRef) {
        missingTextContent.value = WatchReaderContent.Downloading
        if (downloadChapter(chapter).isFailure) {
            missingTextContent.value = if (networkConnectivityObserver.observe().first()) {
                WatchReaderContent.Failed
            } else {
                WatchReaderContent.NoConnection
            }
        }
    }

    private fun retry() {
        val state = uiState.value as? WatchReaderUiState.Loaded ?: return
        trackEvent(
            name = AnalyticsEventNames.READ_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to SOURCE_VALUE),
        )
        coroutineScope.launch { download(observeChapterRef(state.position - 1).first()) }
    }

    private fun toggleRead() {
        val state = uiState.value as? WatchReaderUiState.Loaded ?: return
        coroutineScope.launch {
            val row = dayRows.first().getOrNull(state.position - 1) ?: return@launch
            val isDayCompleted = markDayPassage(
                day = day,
                row = row,
                isRead = !state.passage.isRead,
                source = SOURCE_VALUE,
            )
            if (isDayCompleted) uiAction.emit(WatchReaderUiAction.ShowDayComplete(day))
        }
    }

    private fun openListening() {
        val state = uiState.value as? WatchReaderUiState.Loaded ?: return
        val isActive = isWatchListeningActive(
            day = day,
            chapter = ChapterLocationModel(
                bookId = state.passage.bookId,
                chapterNumber = state.passage.chapters
                    .singleOrNull()
                    ?.number ?: 1,
            ),
        )
        trackEvent(
            name = AnalyticsEventNames.CHAPTER_LISTENING_ENTRY_CLICKED,
            params = mapOf(
                AnalyticsParams.SOURCE to SOURCE_VALUE,
                AnalyticsParams.IS_ACTIVE to isActive,
            ),
        )
        coroutineScope.launch {
            uiAction.emit(
                WatchReaderUiAction.OpenListening(
                    day = day,
                    rowIndex = state.position - 1,
                ),
            )
        }
    }

    private fun openNext() {
        val state = uiState.value as? WatchReaderUiState.Loaded ?: return
        val nextPassage = state.nextPassage ?: return
        trackEvent(
            name = AnalyticsEventNames.READING_SUGGESTION_CLICKED,
            params = mapOf(
                AnalyticsParams.DIRECTION to NEXT_DIRECTION,
                AnalyticsParams.BOOK_ID to nextPassage.bookId.name.lowercase(),
                AnalyticsParams.CHAPTER_NUMBER to (nextPassage.chapters.singleOrNull()?.number ?: 1),
                AnalyticsParams.SOURCE to SOURCE_VALUE,
            ),
        )
        coroutineScope.launch {
            uiAction.emit(
                WatchReaderUiAction.OpenReader(
                    day = day,
                    rowIndex = state.position,
                ),
            )
        }
    }

    private companion object {
        const val SOURCE_VALUE = "watch_reader"
        const val NEXT_DIRECTION = "next"
    }
}
