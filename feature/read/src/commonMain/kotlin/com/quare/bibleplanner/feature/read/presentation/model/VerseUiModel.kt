package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor

data class VerseUiModel(
    val number: Int,
    val heading: String?,
    val text: String,
    val isSelected: Boolean,
    val highlightColor: HighlightColor?,
    // Why: in text order and never overlapping; each one paints over the colour of the whole verse.
    val highlightRanges: List<VerseHighlightRangeUiModel>,
    // Why: a selected phrase leaves isSelected false, since only its words are selected.
    val selectedPhrase: VersePhraseSpanUiModel?,
    val isSaved: Boolean,
    val noteMark: VerseNoteMarkUiModel?,
)
