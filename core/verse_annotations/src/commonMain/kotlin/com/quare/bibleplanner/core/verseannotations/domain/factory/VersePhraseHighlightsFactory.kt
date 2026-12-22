package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef

internal class VersePhraseHighlightsFactory(
    private val highlightRangePainter: HighlightRangePainter,
) {
    // Why: the text is null while the version isn't downloaded; the ranges are then taken as they were written.
    fun create(
        ref: VerseRef,
        text: String?,
        ranges: List<VerseHighlightRange>,
    ): VersePhraseHighlights {
        val (placed, displaced) = ranges.partition { range ->
            isPlaced(
                text = text,
                range = range,
            )
        }
        return VersePhraseHighlights(
            ref = ref,
            ranges = highlightRangePainter.resolveOverlaps(
                text = text ?: getTextFromQuotes(placed),
                ranges = placed,
            ),
            displacedHighlight = displaced
                .maxWithOrNull(
                    compareBy(VerseHighlightRange::updatedAtEpochMillis, VerseHighlightRange::startOffset),
                )?.let { newest ->
                    VerseHighlight(
                        ref = ref,
                        color = newest.color,
                        updatedAtEpochMillis = newest.updatedAtEpochMillis,
                    )
                },
        )
    }

    fun isPlaced(
        text: String?,
        range: VerseHighlightRange,
    ): Boolean = range.quote.isNotEmpty() &&
        range.startOffset >= 0 &&
        range.quote.length == range.endOffset - range.startOffset &&
        (
            text == null ||
                text.startsWith(
                    prefix = range.quote,
                    startIndex = range.startOffset,
                )
        )

    // Why: what no quote covers is filled with a letter, so it reads as an unknown word and nothing merges across it.
    private fun getTextFromQuotes(ranges: List<VerseHighlightRange>): String {
        val text = CharArray(ranges.maxOfOrNull(VerseHighlightRange::endOffset) ?: 0) { UNKNOWN_LETTER }
        ranges.forEach { range ->
            range.quote.forEachIndexed { index, char -> text[range.startOffset + index] = char }
        }
        return text.concatToString()
    }

    private companion object {
        const val UNKNOWN_LETTER = 'x'
    }
}
