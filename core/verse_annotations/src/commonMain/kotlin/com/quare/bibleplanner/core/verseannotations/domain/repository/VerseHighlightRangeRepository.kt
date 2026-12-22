package com.quare.bibleplanner.core.verseannotations.domain.repository

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import kotlinx.coroutines.flow.Flow

interface VerseHighlightRangeRepository {
    fun observeChapterPhrases(chapter: ChapterRef): Flow<List<VersePhraseHighlights>>

    fun observeVersionPhrases(bibleVersionId: String): Flow<List<VersePhraseHighlights>>

    // Why: verses without ranges are left out.
    suspend fun loadPhrases(refs: List<VerseRef>): Map<VerseRef, VersePhraseHighlights>

    suspend fun loadVerseTexts(
        chapter: ChapterRef,
        verseNumbers: IntRange,
    ): Map<Int, String>

    // Why: a null color erases; both return the ranges the changed verses had, which is what restore takes back.
    suspend fun updateColor(
        fragments: List<PhraseFragment>,
        color: HighlightColor?,
    ): Map<VerseRef, List<VerseHighlightRange>>

    suspend fun restore(rangesByVerse: Map<VerseRef, List<VerseHighlightRange>>)

    suspend fun removeAll(refs: List<VerseRef>)

    suspend fun removeDisplaced(refs: List<VerseRef>)

    suspend fun removeAllWithColor(colorKey: String)
}
