package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.books.domain.usecase.DownloadChapter
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveChapterVerses
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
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

    // Why: the connection coming back downloads the chapter by itself, with no tap on "Try again".
    suspend fun downloadWhenOnline(chapters: Flow<ChapterRef>) {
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
}
