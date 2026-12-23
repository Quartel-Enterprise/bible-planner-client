package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapter
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveChapterVerses
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import software.quare.connectivity.NetworkConnectivityObserver

/*
 * Why: a chapter's text comes from the watch and, when it isn't there, from the server, the same way for the day's
 * reading and for the passage of an episode. Each screen has its own, since it keeps what that chapter is waiting for.
 */
internal class WatchChapterTextLoader(
    private val observeChapterVerses: ObserveChapterVerses,
    private val downloadChapter: DownloadChapter,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
) {
    // Why: what to show while the chapter's text isn't on the watch.
    val missingTextContent: StateFlow<WatchReaderContent.Missing>
        field = MutableStateFlow<WatchReaderContent.Missing>(WatchReaderContent.Downloading)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeVerses(chapters: Flow<ChapterRef>): Flow<Pair<ChapterRef, List<WatchVerseModel>>> =
        chapters.flatMapLatest { chapter -> observeChapterVerses(chapter).map { verses -> chapter to verses } }

    suspend fun downloadMissingText(chapters: Flow<ChapterRef>) {
        coroutineScope {
            launch { downloadWhenOnline(chapters) }
            launch { downloadLostText(chapters) }
        }
    }

    suspend fun download(chapter: ChapterRef) {
        missingTextContent.value = WatchReaderContent.Downloading
        if (downloadChapter(chapter).isFailure) {
            missingTextContent.value = if (networkConnectivityObserver.observe().first()) {
                WatchReaderContent.Failed
            } else {
                WatchReaderContent.NoConnection
            }
        }
    }

    // Why: the connection coming back downloads the chapter by itself, with no tap on "Try again".
    private suspend fun downloadWhenOnline(chapters: Flow<ChapterRef>) {
        combine(
            chapters,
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

    // Why: a version whose content changed on the server loses its old texts, maybe with the chapter open.
    private suspend fun downloadLostText(chapters: Flow<ChapterRef>) {
        chapters.collectLatest { chapter ->
            observeChapterVerses(chapter)
                .map { verses -> verses.isNotEmpty() }
                .distinctUntilChanged()
                .dropWhile { hasText -> !hasText }
                .collect { hasText -> if (!hasText) download(chapter) }
        }
    }
}
