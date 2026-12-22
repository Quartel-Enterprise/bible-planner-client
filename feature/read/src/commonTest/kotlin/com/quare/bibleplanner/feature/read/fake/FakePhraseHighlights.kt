package com.quare.bibleplanner.feature.read.fake

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRangesChange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef

/**
 * The saved phrase highlights, in memory. It does not merge or cut overlapping ranges: the annotations module tests
 * that, and the reader only needs an edit it can take back.
 */
internal class FakePhraseHighlights {
    var lastColor: HighlightColor = HighlightColor.Preset(PresetHighlightColor.GREEN)
    private val rangesByVerse = mutableMapOf<VerseRef, List<VerseHighlightRange>>()

    fun apply(
        fragments: List<PhraseFragment>,
        color: HighlightColor,
    ): PhraseHighlightEdit {
        val changed = fragments.filterNot { fragment ->
            fragment.getActiveColorOrNull(rangesByVerse[fragment.ref].orEmpty()) == color
        }
        val previousRangesByVerse = rangesByVerse.toMap()
        changed.forEach { fragment ->
            rangesByVerse[fragment.ref] = rangesByVerse[fragment.ref].orEmpty() + VerseHighlightRange(
                ref = fragment.ref,
                startOffset = fragment.startOffset,
                endOffset = fragment.endOffset,
                color = color,
                quote = fragment.quote,
                updatedAtEpochMillis = 0,
            )
        }
        return PhraseHighlightEdit(
            isApplied = true,
            changesByVerse = changed.map(PhraseFragment::ref).associateWith { ref ->
                VerseRangesChange(
                    previousRanges = previousRangesByVerse[ref].orEmpty(),
                    appliedRanges = rangesByVerse[ref].orEmpty(),
                )
            },
        )
    }

    fun undo(edit: PhraseHighlightEdit) {
        rangesByVerse += edit.changesByVerse.mapValues { (_, change) -> change.previousRanges }
    }

    fun getHighlightedQuotes(): List<Pair<String, HighlightColor>> = rangesByVerse.values
        .flatten()
        .map { range -> range.quote to range.color }
}
