package com.quare.bibleplanner.feature.read.presentation.model

// Why: the part of the selected phrase inside one verse, as offsets into the verse text, end exclusive.
data class VersePhraseSpanUiModel(
    val start: Int,
    val endExclusive: Int,
)
