package com.quare.bibleplanner.feature.chat.presentation.model

import androidx.compose.runtime.Immutable

@Immutable
data class ChatMessageUiModel(
    val id: String,
    val text: String,
    // Why: sorted, apart from each other and inside the text, so a UI can cut the text at them as they are.
    val quotes: List<ChatQuoteUiModel>,
    val isFromUser: Boolean,
    val isStreaming: Boolean,
    val isFailed: Boolean,
)
