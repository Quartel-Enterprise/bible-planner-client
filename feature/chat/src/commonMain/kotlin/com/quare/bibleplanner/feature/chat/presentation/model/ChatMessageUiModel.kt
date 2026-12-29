package com.quare.bibleplanner.feature.chat.presentation.model

data class ChatMessageUiModel(
    val id: String,
    val text: String,
    // Why: sorted, apart from each other and inside the text, so a UI can cut the text at them as they are.
    val quotes: List<ChatQuoteUiModel>,
    val isFromUser: Boolean,
    val isStreaming: Boolean,
    val isFailed: Boolean,
    val isReported: Boolean,
) {
    // Why: only a whole answer of the AI, which is what the stores ask a way to report.
    val canBeReported: Boolean = !isFromUser && !isStreaming && !isFailed
}
