package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapter
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.fake.MarkRequest
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.genesisVerses
import com.quare.bibleplanner.core.watch.fake.watchPlan
import com.quare.bibleplanner.core.watch.fake.wholeBookPassage
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassageModel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The day is read as Genesis 1, Genesis 2 and the whole book of Obadiah: three rows, in this order. Every chapter has
 * four verses, whose text names the version and the chapter.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchReaderPresenterTest {
    private val day = dayLocation(
        weekNumber = 1,
        dayNumber = 1,
    )
    private val genesis1To2 = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = 1..2,
    )
    private val obadiah = wholeBookPassage(BookId.OBA)

    private lateinit var planFlow: MutableStateFlow<SelectedPlanModel?>
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var selectedVersionId: MutableStateFlow<String>
    private lateinit var isOnline: MutableStateFlow<Boolean>
    private lateinit var chapterServer: FakeChapterServer
    private lateinit var markRequests: MutableList<MarkRequest>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var presenter: WatchReaderPresenter
    private lateinit var actions: List<WatchReaderUiAction>

    @Test
    fun `GIVEN a plan that did not load yet WHEN opening the reader THEN shows it loading`() = runTest {
        // Given
        prepareScenario()
        planFlow.value = null

        // When
        runCurrent()

        // Then
        assertEquals(WatchReaderUiState.Loading, presenter.uiState.value)
    }

    @Test
    fun `GIVEN an unread day WHEN opening with no row THEN shows its first chapter`() = runTest {
        // Given
        prepareScenario()

        // When
        val state = loadedState()

        // Then
        assertEquals(
            WatchReaderUiState.Loaded(
                passage = genesisRow(
                    chapterNumber = 1,
                    isRead = false,
                ),
                versionId = VERSION_ID,
                position = 1,
                totalPassages = 3,
                nextPassage = genesisRow(
                    chapterNumber = 2,
                    isRead = false,
                ),
                content = WatchReaderContent.Verses(versesOf(genesis(1))),
            ),
            state,
        )
    }

    @Test
    fun `GIVEN the first chapter read WHEN opening with no row THEN shows the first one still to be read`() = runTest {
        // Given
        prepareScenario(readChapters = setOf(1))

        // When
        val state = loadedState()

        // Then
        assertEquals(2, state.position)
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(2))), state.content)
    }

    @Test
    fun `GIVEN a day all read WHEN opening with no row THEN shows its first chapter`() = runTest {
        // Given
        prepareScenario(
            passages = listOf(genesis1To2, obadiah.copy(isRead = true)),
            readChapters = setOf(1, 2),
        )

        // When
        val state = loadedState()

        // Then
        assertEquals(1, state.position)
    }

    @Test
    fun `GIVEN the reader opened with no row WHEN its chapter is marked THEN stays on it`() = runTest {
        // Given
        prepareScenario()
        val textBefore = loadedState().content

        // When
        presenter.onEvent(WatchReaderUiEvent.OnReadToggle)
        val state = loadedState()

        // Then
        assertEquals(
            genesisRow(
                chapterNumber = 1,
                isRead = true,
            ),
            state.passage,
        )
        assertEquals(1, state.position)
        assertEquals(textBefore, state.content)
    }

    @Test
    fun `GIVEN the first chapter unread WHEN opening the row of another THEN shows that one`() = runTest {
        // Given
        prepareScenario(rowIndex = 1)

        // When
        val state = loadedState()

        // Then
        assertEquals(2, state.position)
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(2))), state.content)
    }

    @Test
    fun `GIVEN a chapter split by the plan WHEN opening it THEN shows only the verses of its row`() = runTest {
        // Given
        prepareScenario(
            passages = listOf(
                genesisVerses(
                    startVerse = 2,
                    endVerse = 3,
                ),
            ),
        )

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(1)).slice(1..2)), state.content)
        assertEquals("1:2-3", state.passage.chapterRanges)
    }

    @Test
    fun `GIVEN a range of verses the chapter does not have WHEN opening it THEN shows the whole chapter`() = runTest {
        // Given
        prepareScenario(
            passages = listOf(
                genesisVerses(
                    startVerse = 3,
                    endVerse = 2,
                ),
            ),
        )

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(1))), state.content)
    }

    @Test
    fun `GIVEN a range with no end WHEN opening it THEN shows the verses from its start`() = runTest {
        // Given
        prepareScenario(
            passages = listOf(
                genesisVerses(
                    startVerse = 3,
                    endVerse = null,
                ),
            ),
        )

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(1)).slice(2..3)), state.content)
    }

    @Test
    fun `GIVEN a day without the row WHEN opening it THEN closes the reader once`() = runTest {
        // Given
        prepareScenario(rowIndex = 3)

        // When
        runCurrent()

        // Then
        assertEquals(listOf<WatchReaderUiAction>(WatchReaderUiAction.Close), actions)
    }

    @Test
    fun `GIVEN a day without chapters WHEN opening it with no row THEN closes the reader once`() = runTest {
        // Given
        prepareScenario(passages = emptyList())

        // When
        runCurrent()

        // Then
        assertEquals(listOf<WatchReaderUiAction>(WatchReaderUiAction.Close), actions)
    }

    @Test
    fun `GIVEN a chapter on screen WHEN another plan is selected THEN closes the reader`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        planFlow.value = watchPlan(
            weeks = emptyList(),
            nextDay = null,
        )
        runCurrent()

        // Then
        assertEquals(listOf<WatchReaderUiAction>(WatchReaderUiAction.Close), actions)
    }

    @Test
    fun `GIVEN a chapter on screen WHEN its text is dropped for a newer one THEN downloads it again`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        chapterServer.dropTexts()
        val state = loadedState()

        // Then
        assertEquals(listOf(genesis(1), genesis(1)), chapterServer.requests)
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(1))), state.content)
    }

    @Test
    fun `GIVEN a whole book without chapters WHEN opening it THEN shows its chapter 1`() = runTest {
        // Given
        prepareScenario(rowIndex = 2)

        // When
        val state = loadedState()

        // Then
        assertEquals(obadiah, state.passage)
        assertEquals(listOf(obadiah1()), chapterServer.requests)
        assertEquals(WatchReaderContent.Verses(versesOf(obadiah1())), state.content)
    }

    @Test
    fun `GIVEN a chapter without its text WHEN the server takes long THEN shows it downloading`() = runTest {
        // Given
        prepareScenario()
        chapterServer.isAnswering.value = false

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Downloading, state.content)
    }

    @Test
    fun `GIVEN a stored chapter WHEN opening it offline THEN shows its text`() = runTest {
        // Given
        prepareScenario(isOnline = false)
        chapterServer.store(genesis(1))

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(1))), state.content)
    }

    @Test
    fun `GIVEN a stored chapter WHEN the server fails THEN still shows its text`() = runTest {
        // Given
        prepareScenario(isServerFailing = true)
        chapterServer.store(genesis(1))

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(1))), state.content)
    }

    @Test
    fun `GIVEN no text and no connection WHEN opening the chapter THEN says so without trying to download`() = runTest {
        // Given
        prepareScenario(isOnline = false)

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.NoConnection, state.content)
        assertTrue(chapterServer.requests.isEmpty())
    }

    @Test
    fun `GIVEN no text and no connection WHEN the network returns THEN downloads it by itself`() = runTest {
        // Given
        prepareScenario(isOnline = false)
        runCurrent()

        // When
        isOnline.value = true
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(1))), state.content)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a chapter downloading WHEN the network drops THEN shows there is no connection`() = runTest {
        // Given
        prepareScenario()
        chapterServer.isAnswering.value = false
        runCurrent()

        // When
        isOnline.value = false
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.NoConnection, state.content)
    }

    @Test
    fun `GIVEN a server that fails WHEN opening a chapter without its text THEN shows the failure`() = runTest {
        // Given
        prepareScenario(isServerFailing = true)

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Failed, state.content)
    }

    @Test
    fun `GIVEN a failed download WHEN retrying THEN shows it downloading and then its text`() = runTest {
        // Given
        prepareScenario(isServerFailing = true)
        runCurrent()
        chapterServer.isFailing = false
        chapterServer.isAnswering.value = false

        // When
        presenter.onEvent(WatchReaderUiEvent.OnRetryClick)
        val contentWhileDownloading = loadedState().content
        chapterServer.isAnswering.value = true
        val content = loadedState().content

        // Then
        assertEquals(WatchReaderContent.Downloading, contentWhileDownloading)
        assertEquals(WatchReaderContent.Verses(versesOf(genesis(1))), content)
    }

    @Test
    fun `GIVEN a failed download WHEN retrying and it fails again THEN shows the failure`() = runTest {
        // Given
        prepareScenario(isServerFailing = true)
        runCurrent()

        // When
        presenter.onEvent(WatchReaderUiEvent.OnRetryClick)
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Failed, state.content)
        assertEquals(listOf(genesis(1), genesis(1)), chapterServer.requests)
    }

    @Test
    fun `GIVEN no text and no connection WHEN retrying THEN still shows there is no connection`() = runTest {
        // Given
        prepareScenario(
            isOnline = false,
            isServerFailing = true,
        )
        runCurrent()

        // When
        presenter.onEvent(WatchReaderUiEvent.OnRetryClick)
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.NoConnection, state.content)
    }

    @Test
    fun `GIVEN a failed download WHEN retrying THEN tracks the tap`() = runTest {
        // Given
        prepareScenario(isServerFailing = true)
        runCurrent()

        // When
        presenter.onEvent(WatchReaderUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>("read_retry_clicked" to mapOf("source" to "watch_reader")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a chapter on screen WHEN the version changes THEN downloads and shows it in the new one`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        selectedVersionId.value = OTHER_VERSION_ID
        val state = loadedState()

        // Then
        val chapter = genesis(1).copy(bibleVersionId = OTHER_VERSION_ID)
        assertEquals(OTHER_VERSION_ID, state.versionId)
        assertEquals(WatchReaderContent.Verses(versesOf(chapter)), state.content)
        assertEquals(listOf(genesis(1), chapter), chapterServer.requests)
    }

    @Test
    fun `GIVEN a stored chapter offline WHEN the version changes to one without it THEN says there is no connection`() =
        runTest {
            // Given
            prepareScenario(isOnline = false)
            chapterServer.store(genesis(1))
            runCurrent()

            // When
            selectedVersionId.value = OTHER_VERSION_ID
            val state = loadedState()

            // Then
            assertEquals(OTHER_VERSION_ID, state.versionId)
            assertEquals(WatchReaderContent.NoConnection, state.content)
        }

    @Test
    fun `GIVEN a chapter on screen WHEN the version changes and the server takes long THEN shows it downloading`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            chapterServer.isAnswering.value = false

            // When
            selectedVersionId.value = OTHER_VERSION_ID
            val state = loadedState()

            // Then
            assertEquals(OTHER_VERSION_ID, state.versionId)
            assertEquals(WatchReaderContent.Downloading, state.content)
        }

    @Test
    fun `GIVEN a version without the chapter offline WHEN going back to the previous one THEN shows its text again`() =
        runTest {
            // Given
            prepareScenario(isOnline = false)
            chapterServer.store(genesis(1))
            runCurrent()
            selectedVersionId.value = OTHER_VERSION_ID
            runCurrent()

            // When
            selectedVersionId.value = VERSION_ID
            val state = loadedState()

            // Then
            assertEquals(VERSION_ID, state.versionId)
            assertEquals(WatchReaderContent.Verses(versesOf(genesis(1))), state.content)
        }

    @Test
    fun `GIVEN a chapter on screen WHEN tapping its version THEN opens the versions and tracks the tap once`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()

            // When
            presenter.onEvent(WatchReaderUiEvent.OnVersionClick)
            runCurrent()

            // Then
            assertEquals(listOf<WatchReaderUiAction>(WatchReaderUiAction.OpenVersions), actions)
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "bible_version_manage_clicked" to mapOf("source" to "watch_reader"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a chapter with another after it WHEN tapping next THEN opens the next row and tracks the tap`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()

            // When
            presenter.onEvent(WatchReaderUiEvent.OnNextClick)
            runCurrent()

            // Then
            assertEquals(listOf(openReader(rowIndex = 1)), actions)
            assertEquals(
                listOf(
                    nextEvent(
                        bookId = "gen",
                        chapterNumber = 2,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a whole book after the chapter WHEN tapping next THEN opens it and tracks its chapter 1`() = runTest {
        // Given
        prepareScenario(rowIndex = 1)
        val nextPassage = loadedState().nextPassage

        // When
        presenter.onEvent(WatchReaderUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertEquals(obadiah, nextPassage)
        assertEquals(listOf(openReader(rowIndex = 2)), actions)
        assertEquals(
            listOf(
                nextEvent(
                    bookId = "oba",
                    chapterNumber = 1,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the second chapter of the day WHEN tapping listen THEN opens the player on its row and tracks it`() =
        runTest {
            // Given
            prepareScenario(rowIndex = 1)
            runCurrent()

            // When
            presenter.onEvent(WatchReaderUiEvent.OnListenClick)
            runCurrent()

            // Then
            assertEquals(
                listOf<WatchReaderUiAction>(
                    WatchReaderUiAction.OpenListening(
                        day = day,
                        rowIndex = 1,
                    ),
                ),
                actions,
            )
            assertEquals(
                listOf(
                    "chapter_listening_entry_clicked" to mapOf<String, Any>(
                        "source" to "watch_reader",
                        "is_active" to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the last chapter of the day WHEN tapping next THEN there is none to open`() = runTest {
        // Given
        prepareScenario(rowIndex = 2)
        val nextPassage = loadedState().nextPassage

        // When
        presenter.onEvent(WatchReaderUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertNull(nextPassage)
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an unread chapter WHEN tapping the mark THEN marks its row as read`() = runTest {
        // Given
        prepareScenario(rowIndex = 1)
        runCurrent()

        // When
        presenter.onEvent(WatchReaderUiEvent.OnReadToggle)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                genesis2MarkRequest(
                    wasRead = false,
                    isRead = true,
                ),
            ),
            markRequests,
        )
    }

    @Test
    fun `GIVEN a read chapter WHEN tapping the mark THEN undoes it`() = runTest {
        // Given
        prepareScenario(
            rowIndex = 1,
            readChapters = setOf(2),
        )
        runCurrent()

        // When
        presenter.onEvent(WatchReaderUiEvent.OnReadToggle)
        val state = loadedState()

        // Then
        assertEquals(
            listOf(
                genesis2MarkRequest(
                    wasRead = true,
                    isRead = false,
                ),
            ),
            markRequests,
        )
        assertEquals(false, state.passage.isRead)
    }

    @Test
    fun `GIVEN a mark that completes the day WHEN tapping it THEN shows the day completed`() = runTest {
        // Given
        prepareScenario(isDayCompletedByMark = true)
        runCurrent()

        // When
        presenter.onEvent(WatchReaderUiEvent.OnReadToggle)
        runCurrent()

        // Then
        assertEquals(listOf<WatchReaderUiAction>(WatchReaderUiAction.ShowDayComplete(day)), actions)
    }

    @Test
    fun `GIVEN a mark that leaves the day unfinished WHEN tapping it THEN stays in the reader`() = runTest {
        // Given
        prepareScenario(isDayCompletedByMark = false)
        runCurrent()

        // When
        presenter.onEvent(WatchReaderUiEvent.OnReadToggle)
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a plan that did not load yet WHEN any button is tapped THEN does nothing`() = runTest {
        // Given
        prepareScenario()
        planFlow.value = null
        runCurrent()

        // When
        presenter.onEvent(WatchReaderUiEvent.OnReadToggle)
        presenter.onEvent(WatchReaderUiEvent.OnNextClick)
        presenter.onEvent(WatchReaderUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertTrue(markRequests.isEmpty())
        assertTrue(chapterServer.requests.isEmpty())
        assertTrue(trackedEvents.isEmpty())
        assertTrue(actions.isEmpty())
    }

    private fun TestScope.loadedState(): WatchReaderUiState.Loaded {
        runCurrent()
        return assertIs<WatchReaderUiState.Loaded>(presenter.uiState.value)
    }

    private fun genesisRow(
        chapterNumber: Int,
        isRead: Boolean,
    ): PassageModel = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = chapterNumber..chapterNumber,
    ).copy(
        isRead = isRead,
        chapterRanges = chapterNumber.toString(),
    )

    private fun genesis(chapterNumber: Int): ChapterRef = ChapterRef(
        bibleVersionId = VERSION_ID,
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
    )

    private fun obadiah1(): ChapterRef = ChapterRef(
        bibleVersionId = VERSION_ID,
        bookId = BookId.OBA,
        chapterNumber = 1,
    )

    private fun openReader(rowIndex: Int): WatchReaderUiAction = WatchReaderUiAction.OpenReader(
        day = day,
        rowIndex = rowIndex,
    )

    private fun nextEvent(
        bookId: String,
        chapterNumber: Int,
    ): Pair<String, Map<String, Any>> = "reading_suggestion_clicked" to mapOf(
        "direction" to "next",
        "book_id" to bookId,
        "chapter_number" to chapterNumber,
        "source" to "watch_reader",
    )

    private fun genesis2MarkRequest(
        wasRead: Boolean,
        isRead: Boolean,
    ): MarkRequest = MarkRequest(
        day = day,
        row = WatchDayPassageModel(
            passageIndex = 0,
            chapterIndex = 1,
            passage = genesisRow(
                chapterNumber = 2,
                isRead = wasRead,
            ),
        ),
        isRead = isRead,
        source = "watch_reader",
    )

    private fun genesisBook(readChapters: Set<Int>): BookDataModel = BookDataModel(
        id = BookId.GEN,
        chapters = (1..2).map { number ->
            BookChapterModel(
                number = number,
                verses = emptyList(),
                isRead = number in readChapters,
                readUpdatedAt = null,
            )
        },
        isRead = false,
        isFavorite = false,
    )

    private fun TestScope.prepareScenario(
        passages: List<PassageModel> = listOf(genesis1To2, obadiah),
        rowIndex: Int? = null,
        readChapters: Set<Int> = emptySet(),
        isOnline: Boolean = true,
        isServerFailing: Boolean = false,
        isDayCompletedByMark: Boolean = false,
    ) {
        planFlow = MutableStateFlow(
            watchPlan(
                weeks = listOf(
                    week(
                        number = 1,
                        days = listOf(
                            planDay(
                                number = 1,
                                passages = passages,
                            ),
                        ),
                    ),
                ),
                nextDay = day,
            ),
        )
        booksRepository = FakeBooksRepository(listOf(genesisBook(readChapters)))
        selectedVersionId = MutableStateFlow(VERSION_ID)
        this@WatchReaderPresenterTest.isOnline = MutableStateFlow(isOnline)
        chapterServer = FakeChapterServer(isServerFailing)
        markRequests = mutableListOf()
        trackedEvents = mutableListOf()
        presenter = WatchReaderPresenter(
            day = day,
            rowIndex = rowIndex,
            coroutineScope = backgroundScope,
            getSelectedVersionId = { selectedVersionId },
            watchChapterTextLoader = WatchChapterTextLoader(
                observeChapterVerses = chapterServer::observeVerses,
                downloadChapter = chapterServer,
                networkConnectivityObserver = { this@WatchReaderPresenterTest.isOnline },
            ),
            markDayPassage = { day, row, isRead, source ->
                markRequests += MarkRequest(
                    day = day,
                    row = row,
                    isRead = isRead,
                    source = source,
                )
                booksRepository.books.value = listOf(
                    genesisBook(if (isRead) readChapters + row.chapterNumber else readChapters - row.chapterNumber),
                )
                isDayCompletedByMark
            },
            isWatchListeningActive = { _, _ -> false },
            trackEvent = { name, params -> trackedEvents += name to params },
            observeSelectedPlan = { planFlow.filterNotNull() },
            booksRepository = booksRepository,
            watchDayPassagesMapper = WatchDayPassagesMapper(ChaptersRangeMapper()),
        )
        actions = mutableListOf<WatchReaderUiAction>().also { collected ->
            backgroundScope.launch { presenter.uiAction.collect(collected::add) }
        }
    }

    private companion object {
        const val VERSION_ID = "ACF"
        const val OTHER_VERSION_ID = "NVI"
    }
}

private fun versesOf(chapter: ChapterRef): List<WatchVerseModel> = (1..4).map { number ->
    WatchVerseModel(
        number = number,
        text = "${chapter.bibleVersionId} ${chapter.bookId} ${chapter.chapterNumber}:$number",
    )
}

// Stores each chapter it answers with, as the real download does.
private class FakeChapterServer(
    var isFailing: Boolean,
) : DownloadChapter {
    val isAnswering = MutableStateFlow(true)
    val requests = mutableListOf<ChapterRef>()
    private val storedChapters = MutableStateFlow<Set<ChapterRef>>(emptySet())

    override suspend fun invoke(chapter: ChapterRef): Result<Unit> {
        requests += chapter
        isAnswering.first { isAnswering -> isAnswering }
        return if (isFailing) {
            Result.failure(IllegalStateException("server error"))
        } else {
            store(chapter)
            Result.success(Unit)
        }
    }

    fun observeVerses(chapter: ChapterRef): Flow<List<WatchVerseModel>> = storedChapters.map { chapters ->
        if (chapter in chapters) versesOf(chapter) else emptyList()
    }

    fun dropTexts() {
        storedChapters.value = emptySet()
    }

    fun store(chapter: ChapterRef) {
        storedChapters.update { chapters -> chapters + chapter }
    }
}
