package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.utils.hasWord
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange

/*
 * Why: the one place with the rules of the ranges of a verse, for a write and for rows synced from another device alike:
 * a new colour takes the part it covers, and the same colour merges with a range it overlaps or touches. The ranges
 * given never overlap, and neither do the ones returned.
 */
internal class HighlightRangePainter {
    fun getPainted(
        text: String,
        ranges: List<VerseHighlightRange>,
        painted: VerseHighlightRange,
    ): List<VerseHighlightRange> {
        val (merged, others) = ranges.partition { range ->
            range.color.key == painted.color.key &&
                range.isTouching(
                    text = text,
                    other = painted,
                )
        }
        val startOffset = (merged + painted).minOf(VerseHighlightRange::startOffset)
        val endOffset = (merged + painted).maxOf(VerseHighlightRange::endOffset)
        val union = painted.copy(
            startOffset = startOffset,
            endOffset = endOffset,
            quote = text.substring(
                startIndex = startOffset,
                endIndex = endOffset,
            ),
            updatedAtEpochMillis = (merged + painted).maxOf(VerseHighlightRange::updatedAtEpochMillis),
        )
        val remaining = getErased(
            text = text,
            ranges = others,
            startOffset = startOffset,
            endOffset = endOffset,
        )
        return (remaining + union).sortedBy(VerseHighlightRange::startOffset)
    }

    fun getErased(
        text: String,
        ranges: List<VerseHighlightRange>,
        startOffset: Int,
        endOffset: Int,
    ): List<VerseHighlightRange> = ranges.flatMap { range ->
        if (range.endOffset <= startOffset || range.startOffset >= endOffset) {
            listOf(range)
        } else {
            listOfNotNull(
                range.cutOrNull(
                    text = text,
                    from = range.startOffset,
                    to = startOffset,
                ),
                range.cutOrNull(
                    text = text,
                    from = endOffset,
                    to = range.endOffset,
                ),
            )
        }
    }

    // Why: painting them from the oldest to the newest leaves each overlap to the newest; the offset breaks a tie alike on every device.
    fun resolveOverlaps(
        text: String,
        ranges: List<VerseHighlightRange>,
    ): List<VerseHighlightRange> = ranges
        .sortedWith(compareBy(VerseHighlightRange::updatedAtEpochMillis, VerseHighlightRange::startOffset))
        .fold(emptyList()) { resolved, range ->
            getPainted(
                text = text,
                ranges = resolved,
                painted = range,
            )
        }

    // Why: two highlighted words side by side have a space or a comma between them, so touching means no word in the gap.
    private fun VerseHighlightRange.isTouching(
        text: String,
        other: VerseHighlightRange,
    ): Boolean {
        val gapStart = minOf(
            a = endOffset,
            b = other.endOffset,
        )
        val gapEnd = maxOf(
            a = startOffset,
            b = other.startOffset,
        )
        return gapStart >= gapEnd ||
            !text
                .substring(
                    startIndex = gapStart,
                    endIndex = gapEnd,
                ).hasWord()
    }

    // Why: what is left of a cut range starts and ends at a word too, not at the space where it was cut.
    private fun VerseHighlightRange.cutOrNull(
        text: String,
        from: Int,
        to: Int,
    ): VerseHighlightRange? {
        val cut = from until to
        val first = cut.firstOrNull { index -> text[index].isLetterOrDigit() } ?: return null
        val end = cut.last { index -> text[index].isLetterOrDigit() } + 1
        return copy(
            startOffset = first,
            endOffset = end,
            quote = text.substring(
                startIndex = first,
                endIndex = end,
            ),
        )
    }
}
