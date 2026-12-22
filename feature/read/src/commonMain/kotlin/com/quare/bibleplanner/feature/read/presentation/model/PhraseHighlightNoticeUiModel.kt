package com.quare.bibleplanner.feature.read.presentation.model

// Why: a second stroke while the message is up is a new message with its own undo, which only the number tells apart.
data class PhraseHighlightNoticeUiModel(
    val strokeNumber: Int,
)
