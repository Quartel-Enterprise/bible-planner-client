package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRangesChange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeVerseHighlightRangeRepository(
    private val changesByVerse: Map<VerseRef, VerseRangesChange> = emptyMap(),
    initialPhrases: List<VersePhraseHighlights> = emptyList(),
) : VerseHighlightRangeRepository {
    val phrases = MutableStateFlow(initialPhrases)
    var updateColorCalls: List<Pair<List<PhraseFragment>, HighlightColor?>> = emptyList()
        private set
    var restoreCalls: List<Map<VerseRef, VerseRangesChange>> = emptyList()
        private set
    var removedColorKeys: List<String> = emptyList()
        private set

    override fun observeChapterPhrases(chapter: ChapterRef): Flow<List<VersePhraseHighlights>> =
        phrases.map { current -> current.filter { it.ref.chapter == chapter } }

    override fun observeVersionPhrases(bibleVersionId: String): Flow<List<VersePhraseHighlights>> =
        phrases.map { current -> current.filter { it.ref.chapter.bibleVersionId == bibleVersionId } }

    override suspend fun loadPhrases(refs: List<VerseRef>): Map<VerseRef, VersePhraseHighlights> =
        phrases.value.filter { it.ref in refs }.associateBy { it.ref }

    override suspend fun updateColor(
        fragments: List<PhraseFragment>,
        color: HighlightColor?,
    ): Map<VerseRef, VerseRangesChange> {
        updateColorCalls = updateColorCalls + (fragments to color)
        return changesByVerse
    }

    override suspend fun restore(changesByVerse: Map<VerseRef, VerseRangesChange>) {
        restoreCalls = restoreCalls + changesByVerse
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
