package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeVerseHighlightRangeRepository(
    private val textByVerse: Map<Int, String> = emptyMap(),
    private val previousRangesByVerse: Map<VerseRef, List<VerseHighlightRange>> = emptyMap(),
    initialPhrases: List<VersePhraseHighlights> = emptyList(),
) : VerseHighlightRangeRepository {
    val phrases = MutableStateFlow(initialPhrases)
    var requestedVerseNumbers: IntRange? = null
        private set
    var updateColorCalls: List<Pair<List<PhraseFragment>, HighlightColor?>> = emptyList()
        private set
    var restoreCalls: List<Map<VerseRef, List<VerseHighlightRange>>> = emptyList()
        private set
    var removedColorKeys: List<String> = emptyList()
        private set

    override fun observeChapterPhrases(chapter: ChapterRef): Flow<List<VersePhraseHighlights>> =
        phrases.map { current -> current.filter { it.ref.chapter == chapter } }

    override fun observeVersionPhrases(bibleVersionId: String): Flow<List<VersePhraseHighlights>> =
        phrases.map { current -> current.filter { it.ref.chapter.bibleVersionId == bibleVersionId } }

    override suspend fun loadPhrases(refs: List<VerseRef>): Map<VerseRef, VersePhraseHighlights> =
        phrases.value.filter { it.ref in refs }.associateBy { it.ref }

    override suspend fun loadVerseTexts(
        chapter: ChapterRef,
        verseNumbers: IntRange,
    ): Map<Int, String> {
        requestedVerseNumbers = verseNumbers
        return textByVerse.filterKeys { it in verseNumbers }
    }

    override suspend fun updateColor(
        fragments: List<PhraseFragment>,
        color: HighlightColor?,
    ): Map<VerseRef, List<VerseHighlightRange>> {
        updateColorCalls = updateColorCalls + (fragments to color)
        return previousRangesByVerse
    }

    override suspend fun restore(rangesByVerse: Map<VerseRef, List<VerseHighlightRange>>) {
        restoreCalls = restoreCalls + rangesByVerse
    }

    override suspend fun removeAll(refs: List<VerseRef>) {
        phrases.value = phrases.value.filterNot { it.ref in refs }
    }

    override suspend fun removeDisplaced(refs: List<VerseRef>) {
        phrases.value = phrases.value.map { verse ->
            if (verse.ref in refs) verse.copy(displacedHighlight = null) else verse
        }
    }

    override suspend fun removeAllWithColor(colorKey: String) {
        removedColorKeys = removedColorKeys + colorKey
    }
}
