package com.quare.bibleplanner.feature.verse.annotations.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor

data class AnnotationPhraseUiModel(
    val quote: String,
    val color: HighlightColor,
)
