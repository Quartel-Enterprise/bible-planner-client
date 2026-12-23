package com.quare.bibleplanner.core.watch.presentation.chapter

import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapter
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.presentation.reader.WatchChapterTextLoader
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Genesis 3, opened from the episode that talks about it. Its text names the version it is in.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchChapterPresenterTest {
    private lateinit var selectedVersionId: MutableStateFlow<String>
    private lateinit var isOnline: MutableStateFlow<Boolean>
    private lateinit var server: FakeEpisodeChapterServer
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var presenter: WatchChapterPresenter

    @Test
    fun `GIVEN a chapter on the watch WHEN opening it offline THEN shows its text in the chosen version`() = runTest {
        // Given
        prepareScenario(
            storedVersionIds = setOf(VERSION_ID),
            isOnline = false,
        )

        // When
        val state = loadedState()

        // Then
        assertEquals(
            WatchChapterUiState.Loaded(
                bookId = BookId.GEN,
                chapterNumber = CHAPTER_NUMBER,
                versionId = VERSION_ID,
                content = textIn(VERSION_ID),
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a chapter that is not on the watch WHEN opening it THEN downloads and shows it`() = runTest {
        // Given
        prepareScenario()

        // When
        val state = loadedState()

        // Then
        assertEquals(textIn(VERSION_ID), state.content)
        assertEquals(listOf(genesis3In(VERSION_ID)), server.requests)
    }

    @Test
    fun `GIVEN a server that takes long WHEN opening a chapter without its text THEN shows it downloading`() = runTest {
        // Given
        prepareScenario()
        server.isAnswering.value = false

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.Downloading, state.content)
    }

    @Test
    fun `GIVEN no text and no connection WHEN opening the chapter THEN says there is no connection`() = runTest {
        // Given
        prepareScenario(isOnline = false)

        // When
        val state = loadedState()

        // Then
        assertEquals(WatchReaderContent.NoConnection, state.content)
        assertTrue(server.requests.isEmpty())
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
        assertEquals(textIn(VERSION_ID), state.content)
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
    fun `GIVEN a failed download WHEN retrying THEN downloads it again and tracks the tap`() = runTest {
        // Given
        prepareScenario(isServerFailing = true)
        runCurrent()
        server.isFailing = false

        // When
        presenter.onEvent(WatchChapterUiEvent.OnRetryClick)
        val state = loadedState()

        // Then
        assertEquals(textIn(VERSION_ID), state.content)
        assertEquals(listOf(genesis3In(VERSION_ID), genesis3In(VERSION_ID)), server.requests)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>("read_retry_clicked" to mapOf("source" to "watch_chapter")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a chapter on screen WHEN the version changes THEN shows its text in the new one`() = runTest {
        // Given
        prepareScenario(storedVersionIds = setOf(VERSION_ID))
        runCurrent()

        // When
        selectedVersionId.value = OTHER_VERSION_ID
        val state = loadedState()

        // Then
        assertEquals(OTHER_VERSION_ID, state.versionId)
        assertEquals(textIn(OTHER_VERSION_ID), state.content)
    }

    @Test
    fun `GIVEN a failed download WHEN retrying after the version changed THEN downloads the new version`() = runTest {
        // Given
        prepareScenario(isServerFailing = true)
        runCurrent()
        selectedVersionId.value = OTHER_VERSION_ID
        runCurrent()
        server.isFailing = false

        // When
        presenter.onEvent(WatchChapterUiEvent.OnRetryClick)
        val state = loadedState()

        // Then
        assertEquals(textIn(OTHER_VERSION_ID), state.content)
        assertEquals(genesis3In(OTHER_VERSION_ID), server.requests.last())
    }

    private fun TestScope.loadedState(): WatchChapterUiState.Loaded {
        runCurrent()
        return assertIs<WatchChapterUiState.Loaded>(presenter.uiState.value)
    }

    private fun genesis3In(versionId: String): ChapterRef = ChapterRef(
        bibleVersionId = versionId,
        bookId = BookId.GEN,
        chapterNumber = CHAPTER_NUMBER,
    )

    private fun textIn(versionId: String): WatchReaderContent =
        WatchReaderContent.Verses(episodeChapterVerses(genesis3In(versionId)))

    private fun TestScope.prepareScenario(
        storedVersionIds: Set<String> = emptySet(),
        isOnline: Boolean = true,
        isServerFailing: Boolean = false,
    ) {
        selectedVersionId = MutableStateFlow(VERSION_ID)
        this@WatchChapterPresenterTest.isOnline = MutableStateFlow(isOnline)
        server = FakeEpisodeChapterServer(
            storedChapters = storedVersionIds.map(::genesis3In).toSet(),
            isFailing = isServerFailing,
        )
        trackedEvents = mutableListOf()
        presenter = WatchChapterPresenter(
            bookId = BookId.GEN,
            chapterNumber = CHAPTER_NUMBER,
            coroutineScope = backgroundScope,
            getSelectedVersionId = { selectedVersionId },
            watchChapterTextLoader = WatchChapterTextLoader(
                observeChapterVerses = server::observeVerses,
                downloadChapter = server,
                networkConnectivityObserver = { this@WatchChapterPresenterTest.isOnline },
            ),
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    private companion object {
        const val VERSION_ID = "ACF"
        const val OTHER_VERSION_ID = "NVI"
        const val CHAPTER_NUMBER = 3
    }
}

private fun episodeChapterVerses(chapter: ChapterRef): List<WatchVerseModel> = listOf(
    WatchVerseModel(
        number = 1,
        text = "${chapter.bibleVersionId} ${chapter.bookId} ${chapter.chapterNumber}:1",
    ),
)

// Stores each chapter it answers with, as the real download does.
private class FakeEpisodeChapterServer(
    var isFailing: Boolean,
    storedChapters: Set<ChapterRef>,
) : DownloadChapter {
    val isAnswering = MutableStateFlow(true)
    val requests = mutableListOf<ChapterRef>()
    private val storedChapters = MutableStateFlow(storedChapters)

    override suspend fun invoke(chapter: ChapterRef): Result<Unit> {
        requests += chapter
        isAnswering.first { isAnswering -> isAnswering }
        return if (isFailing) {
            Result.failure(IllegalStateException("server error"))
        } else {
            storedChapters.update { chapters -> chapters + chapter }
            Result.success(Unit)
        }
    }

    fun observeVerses(chapter: ChapterRef): Flow<List<WatchVerseModel>> = storedChapters.map { chapters ->
        if (chapter in chapters) episodeChapterVerses(chapter) else emptyList()
    }
}
