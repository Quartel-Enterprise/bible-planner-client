package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.verseannotations.data.mapper.SyncTimestampMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseHighlightMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseHighlightRangeMapper
import com.quare.bibleplanner.core.verseannotations.data.repository.VerseHighlightRangeRepositoryImpl
import com.quare.bibleplanner.core.verseannotations.domain.factory.HighlightRangePainter
import com.quare.bibleplanner.core.verseannotations.domain.factory.VersePhraseHighlightsFactory

// The repository with its real rules over in-memory tables, for the test classes that cover it.
internal class VerseHighlightRangeRepositoryFactory(
    private val rangeDao: FakeVerseHighlightRangeDao,
    private val highlightDao: FakeVerseHighlightDao,
) {
    fun create(now: Long): VerseHighlightRangeRepositoryImpl {
        val painter = HighlightRangePainter()
        return VerseHighlightRangeRepositoryImpl(
            verseHighlightRangeDao = rangeDao,
            verseHighlightDao = highlightDao,
            verseHighlightMapper = VerseHighlightMapper(SyncTimestampMapper()),
            verseHighlightRangeMapper = VerseHighlightRangeMapper(SyncTimestampMapper()),
            versePhraseHighlightsFactory = VersePhraseHighlightsFactory(painter),
            highlightRangePainter = painter,
            runInTransaction = { block -> block() },
            currentTimestampProvider = { now },
        )
    }
}
