package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.feature.read.presentation.model.VersePhraseSpanUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel

/*
 * Why: the selected words with no colour of their own, which take the selection's tint. A highlighted word keeps its
 * colour while selected, or choosing one in the panel would show no change; the dotted line under it says the rest.
 */
internal fun VerseUiModel.getUncoloredSelectedSpans(): List<VersePhraseSpanUiModel> {
    val phrase = selectedPhrase
    if (phrase == null || highlightColor != null) return emptyList()
    val coloredRanges = highlightRanges.filter { range ->
        range.start < phrase.endExclusive && range.endExclusive > phrase.start
    }
    val starts = listOf(phrase.start) + coloredRanges.map { range -> range.endExclusive }
    val ends = coloredRanges.map { range -> range.start } + phrase.endExclusive
    return starts
        .zip(ends) { start, end ->
            VersePhraseSpanUiModel(
                start = start,
                endExclusive = end,
            )
        }.filter { span -> span.start < span.endExclusive }
}

internal fun VerseUiModel.getColoredSelectedSpans(): List<VersePhraseSpanUiModel> {
    val phrase = selectedPhrase ?: return emptyList()
    if (highlightColor != null) return listOf(phrase)
    return highlightRanges
        .map { range ->
            VersePhraseSpanUiModel(
                start = maxOf(range.start, phrase.start),
                endExclusive = minOf(range.endExclusive, phrase.endExclusive),
            )
        }.filter { span -> span.start < span.endExclusive }
}
