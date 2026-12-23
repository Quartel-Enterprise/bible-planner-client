package com.quare.bibleplanner.core.watch.presentation.chapter

import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watch.presentation.reader.WatchChapterTextLoader
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent
import com.quare.bibleplanner.core.watch.presentation.trackAutomatically
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/*
 * Why: the passage an episode talks about. It isn't a day of the plan, so there is no mark, listening or next passage:
 * a swipe goes back to the episode.
 */
class WatchChapterPresenter internal constructor(
    private val bookId: BookId,
    private val chapterNumber: Int,
    private val coroutineScope: CoroutineScope,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
    private val watchChapterTextLoader: WatchChapterTextLoader,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchChapterUiState>
        field = MutableStateFlow<WatchChapterUiState>(WatchChapterUiState.Loading)

    init {
        coroutineScope.launch { watchChapterTextLoader.downloadMissingText(observeChapterRef()) }
        coroutineScope.launch { observeUiState() }
    }

    fun onEvent(event: WatchChapterUiEvent) {
        event.analytics.trackAutomatically(trackEvent)
        when (event) {
            WatchChapterUiEvent.OnRetryClick -> coroutineScope.launch {
                watchChapterTextLoader.download(observeChapterRef().first())
            }
        }
    }

    private suspend fun observeUiState() {
        combine(
            watchChapterTextLoader.observeVerses(observeChapterRef()),
            watchChapterTextLoader.missingTextContent,
        ) { (chapter, verses), missingTextContent ->
            WatchChapterUiState.Loaded(
                bookId = bookId,
                chapterNumber = chapterNumber,
                versionId = chapter.bibleVersionId,
                content = if (verses.isEmpty()) missingTextContent else WatchReaderContent.Verses(verses),
            )
        }.collect { state -> uiState.value = state }
    }

    private fun observeChapterRef(): Flow<ChapterRef> = getSelectedVersionId()
        .distinctUntilChanged()
        .map { versionId ->
            ChapterRef(
                bibleVersionId = versionId,
                bookId = bookId,
                chapterNumber = chapterNumber,
            )
        }
}
