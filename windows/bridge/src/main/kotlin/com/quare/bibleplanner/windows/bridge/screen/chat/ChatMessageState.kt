package com.quare.bibleplanner.windows.bridge.screen.chat

import kotlinx.serialization.Serializable

@Serializable
internal data class ChatMessageState(
    val id: String,
    val text: String,
    val quotes: List<ChatQuoteState>,
    val isFromUser: Boolean,
    val isStreaming: Boolean,
    val isFailed: Boolean,
)
