package com.quare.bibleplanner.core.verseannotations.domain.repository

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRangesChange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import kotlinx.coroutines.flow.Flow

interface VerseHighlightRangeRepository {
    fun observeChapterPhrases(chapter: ChapterRef): Flow<List<VersePhraseHighlights>>

    fun observeVersionPhrases(bibleVersionId: String): Flow<List<VersePhraseHighlights>>

    // Why: verses without ranges are left out.
    suspend fun loadPhrases(refs: List<VerseRef>): Map<VerseRef, VersePhraseHighlights>

    // Why: a null color erases; only the verses that changed are returned, for restore to take back.
    suspend fun updateColor(
        fragments: List<PhraseFragment>,
        color: HighlightColor?,
    ): Map<VerseRef, VerseRangesChange>

    // Why: a verse edited again since, here or on another device, is left alone: its newer highlights would be lost.
    suspend fun restore(changesByVerse: Map<VerseRef, VerseRangesChange>)

    suspend fun removeAll(refs: List<VerseRef>)

    suspend fun removeDisplaced(refs: List<VerseRef>)

    suspend fun removeAllWithColor(colorKey: String)
}
