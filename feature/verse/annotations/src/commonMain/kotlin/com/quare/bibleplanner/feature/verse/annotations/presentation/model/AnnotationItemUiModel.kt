package com.quare.bibleplanner.feature.verse.annotations.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.AnnotatedPassage

data class AnnotationItemUiModel(
    val key: String,
    val passage: AnnotatedPassage,
    val text: String,
    // Why: the highlighted phrases of the passage in text order, empty when only whole verses are highlighted.
    val phrases: List<AnnotationPhraseUiModel>,
    val versionAbbreviation: String,
)
