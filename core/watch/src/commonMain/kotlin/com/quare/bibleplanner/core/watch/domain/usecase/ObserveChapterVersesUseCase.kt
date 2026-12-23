package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.GetVersesWithTextsByChapterIdFlowUseCase
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.dao.ChapterDao
import com.quare.bibleplanner.core.provider.room.relation.VerseWithTexts
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class ObserveChapterVersesUseCase(
    private val chapterDao: ChapterDao,
    private val getVersesWithTexts: GetVersesWithTextsByChapterIdFlowUseCase,
) : ObserveChapterVerses {
    // Why: the chapter's row is observed too, since a first launch may still be inserting the Bible's.
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(chapter: ChapterRef): Flow<List<WatchVerseModel>> = chapterDao
        .getChaptersByBookIdFlow(chapter.bookId.name)
        .map { chapters -> chapters.find { entity -> entity.number == chapter.chapterNumber }?.id }
        .distinctUntilChanged()
        .flatMapLatest { chapterId ->
            if (chapterId == null) {
                flowOf(emptyList())
            } else {
                getVersesWithTexts(chapterId).map { verses -> verses.toWatchVerses(chapter.bibleVersionId) }
            }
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
