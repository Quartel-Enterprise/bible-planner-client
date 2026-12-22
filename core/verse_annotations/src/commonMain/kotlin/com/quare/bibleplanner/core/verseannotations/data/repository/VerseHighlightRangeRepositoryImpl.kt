package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.dao.VerseHighlightDao
import com.quare.bibleplanner.core.provider.room.dao.VerseHighlightRangeDao
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeWithText
import com.quare.bibleplanner.core.provider.room.transaction.DatabaseTransactionRunner
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseHighlightMapper
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseHighlightRangeMapper
import com.quare.bibleplanner.core.verseannotations.domain.factory.HighlightRangePainter
import com.quare.bibleplanner.core.verseannotations.domain.factory.VersePhraseHighlightsFactory
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRangesChange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class VerseHighlightRangeRepositoryImpl(
    private val verseHighlightRangeDao: VerseHighlightRangeDao,
    private val verseHighlightDao: VerseHighlightDao,
    private val verseHighlightMapper: VerseHighlightMapper,
    private val verseHighlightRangeMapper: VerseHighlightRangeMapper,
    private val versePhraseHighlightsFactory: VersePhraseHighlightsFactory,
    private val highlightRangePainter: HighlightRangePainter,
    private val runInTransaction: DatabaseTransactionRunner,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : VerseHighlightRangeRepository {
    // Why: the query also reads the verse texts, so a version download would re-emit the same ranges for every chapter.
    override fun observeChapterPhrases(chapter: ChapterRef): Flow<List<VersePhraseHighlights>> = verseHighlightRangeDao
        .getChapterRangesFlow(
            bibleVersionId = chapter.bibleVersionId,
            bookId = chapter.bookId.name,
            chapterNumber = chapter.chapterNumber,
        ).distinctUntilChanged()
        .map(::toPhrases)

    override fun observeVersionPhrases(bibleVersionId: String): Flow<List<VersePhraseHighlights>> =
        verseHighlightRangeDao
            .getVersionRangesFlow(bibleVersionId)
            .distinctUntilChanged()
            .map(::toPhrases)

    override suspend fun loadPhrases(refs: List<VerseRef>): Map<VerseRef, VersePhraseHighlights> =
        toPhrases(getStoredRanges(refs)).associateBy(VersePhraseHighlights::ref)

    override suspend fun updateColor(
        fragments: List<PhraseFragment>,
        color: HighlightColor?,
    ): Map<VerseRef, VerseRangesChange> {
        val changesByVerse = mutableMapOf<VerseRef, VerseRangesChange>()
        val now = currentTimestampProvider.getCurrentTimestamp()
        runInTransaction {
            val refs = fragments.map(PhraseFragment::ref)
            keepDisplacedColors(
                refs = refs,
                now = now,
            )
            val storedByRef = getStoredRanges(refs).toRangesByRef()
            val textByRef = getTexts(refs)
            val changes = fragments.groupBy(PhraseFragment::ref).flatMap { (ref, verseFragments) ->
                val text = textByRef[ref] ?: return@flatMap emptyList()
                // Why: a text that changed since the phrase was selected has other words at its offsets.
                val matching = verseFragments.filter { fragment ->
                    text.startsWith(
                        prefix = fragment.quote,
                        startIndex = fragment.startOffset,
                    )
                }
                if (matching.isEmpty()) return@flatMap emptyList()
                val stored = storedByRef[ref].orEmpty()
                val current = createPhrases(
                    ref = ref,
                    stored = stored,
                ).ranges
                val edited = matching.fold(current) { ranges, fragment ->
                    getEditedRanges(
                        text = text,
                        current = ranges,
                        fragment = fragment,
                        color = color,
                        now = now,
                    )
                }
                getChanges(
                    stored = stored,
                    target = edited,
                    now = now,
                ).also { verseChanges ->
                    if (verseChanges.isNotEmpty()) {
                        changesByVerse[ref] = VerseRangesChange(
                            previousRanges = current,
                            appliedRanges = edited,
                        )
                    }
                }
            }
            upsert(changes)
        }
        return changesByVerse
    }

    override suspend fun restore(changesByVerse: Map<VerseRef, VerseRangesChange>) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        runInTransaction {
            val storedByRef = getStoredRanges(changesByVerse.keys.toList()).toRangesByRef()
            upsert(
                changesByVerse.flatMap { (ref, change) ->
                    val stored = storedByRef[ref].orEmpty()
                    val current = createPhrases(
                        ref = ref,
                        stored = stored,
                    ).ranges
                    if (current isSameAs change.appliedRanges) {
                        getChanges(
                            stored = stored,
                            target = change.previousRanges,
                            now = now,
                        )
                    } else {
                        emptyList()
                    }
                },
            )
        }
    }

    // Why: a range whose colour only a newer version of the app knows was never shown here, so it is kept.
    override suspend fun removeAll(refs: List<VerseRef>) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        runInTransaction {
            remove(
                stored = getStoredRanges(refs).filter { stored ->
                    verseHighlightRangeMapper.toDomainOrNull(stored.range) != null
                },
                now = now,
            )
        }
    }

    override suspend fun removeDisplaced(refs: List<VerseRef>) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        runInTransaction {
            remove(
                stored = getStoredRanges(refs).filter(::isDisplaced),
                now = now,
            )
        }
    }

    // Why: colours belong to the version-independent palette, so this clears every version.
    override suspend fun removeAllWithColor(colorKey: String) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        runInTransaction {
            upsert(verseHighlightRangeDao.getRangesByColor(colorKey).toTombstones(now))
        }
    }

    /*
     * Why: the offsets of a displaced range mean nothing in the verse's current text, and a new range starting at the
     * same one would overwrite it, so before an edit its colour becomes the verse highlight it is already shown as.
     * A verse colour only a newer version of the app knows is neither overwritten nor shown, so there the range stays.
     */
    private suspend fun keepDisplacedColors(
        refs: List<VerseRef>,
        now: Long,
    ) {
        val stored = getStoredRanges(refs).filter(::isDisplaced)
        if (stored.isEmpty()) return
        val colorKeyByRef = loadVerseColorKeys(refs)
        val displaced = stored.filter { range ->
            colorKeyByRef[verseHighlightRangeMapper.toVerseRef(range.range)]
                ?.let { colorKey -> HighlightColor.fromKey(colorKey) != null }
                ?: true
        }
        val displacedHighlights = toPhrases(displaced).mapNotNull(VersePhraseHighlights::displacedHighlight)
        val kept = displacedHighlights.filter { highlight -> highlight.ref !in colorKeyByRef }
        verseHighlightDao.upsertHighlights(
            kept.map { highlight ->
                verseHighlightMapper.toPendingEntity(
                    ref = highlight.ref,
                    color = highlight.color,
                    updatedAtEpochMillis = now,
                )
            },
        )
        remove(
            stored = displaced,
            now = now,
        )
    }

    private suspend fun loadVerseColorKeys(refs: List<VerseRef>): Map<VerseRef, String> = refs
        .groupBy(VerseRef::chapter)
        .flatMap { (chapter, chapterRefs) ->
            verseHighlightDao
                .getHighlights(
                    bibleVersionId = chapter.bibleVersionId,
                    bookId = chapter.bookId.name,
                    chapterNumber = chapter.chapterNumber,
                    verseNumbers = chapterRefs.map(VerseRef::verseNumber),
                ).mapNotNull { highlight ->
                    highlight.color?.let { colorKey ->
                        VerseRef(
                            chapter = chapter,
                            verseNumber = highlight.verseNumber,
                        ) to colorKey
                    }
                }
        }.toMap()

    private fun getEditedRanges(
        text: String,
        current: List<VerseHighlightRange>,
        fragment: PhraseFragment,
        color: HighlightColor?,
        now: Long,
    ): List<VerseHighlightRange> = if (color == null) {
        highlightRangePainter.getErased(
            text = text,
            ranges = current,
            startOffset = fragment.startOffset,
            endOffset = fragment.endOffset,
        )
    } else {
        highlightRangePainter.getPainted(
            text = text,
            ranges = current,
            painted = VerseHighlightRange(
                ref = fragment.ref,
                startOffset = fragment.startOffset,
                endOffset = fragment.endOffset,
                color = color,
                quote = fragment.quote,
                updatedAtEpochMillis = now,
            ),
        )
    }

    /*
     * Why: rows that already say the same are left alone; re-marking them pending would cost a push and a realtime
     * broadcast per device. A range whose colour this version doesn't know isn't shown, so it isn't removed either, nor
     * is a displaced one, which the edit didn't reach.
     */
    private fun getChanges(
        stored: List<VerseHighlightRangeWithText>,
        target: List<VerseHighlightRange>,
        now: Long,
    ): List<VerseHighlightRangeRow> {
        val known = stored
            .filter { verseHighlightRangeMapper.toDomainOrNull(it.range) != null && !isDisplaced(it) }
            .map(VerseHighlightRangeWithText::range)
        val targetRows = target.map { range ->
            verseHighlightRangeMapper.toPendingEntity(
                range = range,
                updatedAtEpochMillis = now,
            )
        }
        val written = targetRows.filter { row ->
            known.none { entity ->
                entity.startOffset == row.startOffset &&
                    entity.endOffset == row.endOffset &&
                    entity.color == row.color &&
                    entity.quote == row.quote
            }
        }
        val removed = known.filter { entity -> targetRows.none { row -> row.startOffset == entity.startOffset } }
        return written + removed.toTombstones(now)
    }

    // Why: the time of the edit is left out, since the server stamps its own when the range comes back from a sync.
    private infix fun List<VerseHighlightRange>.isSameAs(other: List<VerseHighlightRange>): Boolean =
        toTimelessSet() == other.toTimelessSet()

    private fun List<VerseHighlightRange>.toTimelessSet(): Set<VerseHighlightRange> =
        map { range -> range.copy(updatedAtEpochMillis = 0) }.toSet()

    private suspend fun remove(
        stored: List<VerseHighlightRangeWithText>,
        now: Long,
    ) {
        upsert(stored.map(VerseHighlightRangeWithText::range).toTombstones(now))
    }

    private suspend fun upsert(entities: List<VerseHighlightRangeRow>) {
        if (entities.isNotEmpty()) verseHighlightRangeDao.upsertRanges(entities)
    }

    private fun List<VerseHighlightRangeRow>.toTombstones(now: Long): List<VerseHighlightRangeRow> = map { entity ->
        entity.copy(
            color = null,
            updatedAtEpochMillis = now,
            isPendingSync = true,
        )
    }

    private suspend fun getStoredRanges(refs: List<VerseRef>): List<VerseHighlightRangeWithText> = refs
        .groupBy(VerseRef::chapter)
        .flatMap { (chapter, chapterRefs) ->
            verseHighlightRangeDao.getRanges(
                bibleVersionId = chapter.bibleVersionId,
                bookId = chapter.bookId.name,
                chapterNumber = chapter.chapterNumber,
                verseNumbers = chapterRefs.map(VerseRef::verseNumber),
            )
        }

    private suspend fun getTexts(refs: List<VerseRef>): Map<VerseRef, String> = refs
        .groupBy(VerseRef::chapter)
        .flatMap { (chapter, chapterRefs) ->
            val verseNumbers = chapterRefs.map(VerseRef::verseNumber)
            verseHighlightRangeDao
                .getVerseTexts(
                    bibleVersionId = chapter.bibleVersionId,
                    bookId = chapter.bookId.name,
                    chapterNumber = chapter.chapterNumber,
                    firstVerse = verseNumbers.min(),
                    lastVerse = verseNumbers.max(),
                ).map { verse ->
                    VerseRef(
                        chapter = chapter,
                        verseNumber = verse.verseNumber,
                    ) to verse.text
                }
        }.toMap()

    private fun List<VerseHighlightRangeWithText>.toRangesByRef(): Map<VerseRef, List<VerseHighlightRangeWithText>> =
        groupBy { stored -> verseHighlightRangeMapper.toVerseRef(stored.range) }

    private fun toPhrases(stored: List<VerseHighlightRangeWithText>): List<VersePhraseHighlights> = stored
        .toRangesByRef()
        .map { (ref, ranges) ->
            createPhrases(
                ref = ref,
                stored = ranges,
            )
        }

    private fun createPhrases(
        ref: VerseRef,
        stored: List<VerseHighlightRangeWithText>,
    ): VersePhraseHighlights = versePhraseHighlightsFactory.create(
        ref = ref,
        text = stored.firstNotNullOfOrNull(VerseHighlightRangeWithText::verseText),
        ranges = stored.mapNotNull { verseHighlightRangeMapper.toDomainOrNull(it.range) },
    )

    private fun isDisplaced(stored: VerseHighlightRangeWithText): Boolean = verseHighlightRangeMapper
        .toDomainOrNull(stored.range)
        ?.let { range ->
            !versePhraseHighlightsFactory.isPlaced(
                text = stored.verseText,
                range = range,
            )
        } == true
}
