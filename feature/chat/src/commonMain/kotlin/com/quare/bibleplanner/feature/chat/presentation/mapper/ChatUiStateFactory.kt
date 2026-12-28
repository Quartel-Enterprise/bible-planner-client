package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.feature.chat.presentation.model.ChatHistoryUiState
import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState

internal fun createEmptyChatUiState(): ChatUiState = ChatUiState(
    activeConversationId = null,
    contextLabel = null,
    messages = emptyList(),
    pendingQuestion = null,
    suggestions = emptyList(),
    isSuggestionBarExpanded = false,
    input = "",
    inputMode = ChatInputMode.ENABLED,
    cooldownSeconds = 0,
    quota = null,
    isThinking = false,
    isAnswering = false,
    failure = null,
    history = ChatHistoryUiState(
        isOpen = false,
        query = "",
        groups = emptyList(),
        hasConversations = false,
        expandedActionsId = null,
        renamingId = null,
        renameDraft = "",
        deletingId = null,
    ),
)
