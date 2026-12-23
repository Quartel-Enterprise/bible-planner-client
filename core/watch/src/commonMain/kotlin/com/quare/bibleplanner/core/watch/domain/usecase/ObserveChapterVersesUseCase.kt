package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.GetChapterIdUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesWithTextsByChapterIdFlowUseCase
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.relation.VerseWithTexts
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class ObserveChapterVersesUseCase(
    private val getChapterId: GetChapterIdUseCase,
    private val getVersesWithTexts: GetVersesWithTextsByChapterIdFlowUseCase,
) : ObserveChapterVerses {
    override fun invoke(chapter: ChapterRef): Flow<List<WatchVerseModel>> = flow {
        val chapterId = getChapterId(
            bookId = chapter.bookId,
            chapterNumber = chapter.chapterNumber,
        )
        emitAll(
            if (chapterId == null) {
                flowOf(emptyList())
            } else {
                getVersesWithTexts(chapterId).map { verses -> verses.toWatchVerses(chapter.bibleVersionId) }
            },
        )
    }.distinctUntilChanged()

    private fun List<VerseWithTexts>.toWatchVerses(versionId: String): List<WatchVerseModel> = mapNotNull { verse ->
        verse.texts
            .find { text -> text.bibleVersionId == versionId }
            ?.let { text ->
                WatchVerseModel(
                    number = verse.verse.number,
                    text = text.text,
                )
            }
    }.sortedBy(WatchVerseModel::number)
}
