package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection

internal fun PhraseFragment.getStart(): VersePosition = VersePosition(
    verseNumber = ref.verseNumber,
    offset = startOffset,
)

internal fun PhraseFragment.getEnd(): VersePosition = VersePosition(
    verseNumber = ref.verseNumber,
    offset = endOffset,
)

// Why: only for a selection that is a phrase, whose fragments are never empty and come in text order.
internal fun VerseSelection.getPhraseStart(): VersePosition = phrase.first().getStart()

internal fun VerseSelection.getPhraseEnd(): VersePosition = phrase.last().getEnd()

internal infix fun VersePosition.isBefore(other: VersePosition): Boolean = compareValuesBy(
    this,
    other,
    VersePosition::verseNumber,
    VersePosition::offset,
) < 0
