package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState

/*
 * Why: only one answer streams at a time, so another thread's send still blocks a new question, but its
 * question and its failure belong to that thread's screen.
 */
internal fun ChatUiState.applySend(
    send: ChatSendModel?,
    isOfThisThread: Boolean,
): ChatUiState {
    val threadSend = send?.takeIf { isOfThisThread }
    val pending = threadSend?.takeIf { it.isStreaming && !it.isAccepted }?.request?.message
    return copy(
        pendingQuestion = pending,
        isThinking = isThinking || pending != null,
        isAnswering = send?.isStreaming == true,
        failure = threadSend?.failure?.takeUnless { threadSend.isAccepted && it.isOfTheAnswer() },
    )
}

// Why: once the server took the question, its own "failed" message tells these, with the retry that doesn't ask twice.
private fun ChatSendFailureModel.isOfTheAnswer(): Boolean =
    this is ChatSendFailureModel.Generic || this is ChatSendFailureModel.Connection
