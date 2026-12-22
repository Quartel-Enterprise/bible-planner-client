package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor

// Why: plain offsets into the verse text, end exclusive, which SwiftUI and React can use as they are.
data class VerseHighlightRangeUiModel(
    val start: Int,
    val endExclusive: Int,
    val color: HighlightColor,
)
