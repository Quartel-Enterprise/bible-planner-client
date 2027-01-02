package com.quare.bibleplanner.windows.bridge.screen.chat

import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.serialization.Serializable

/*
 * Why: pendingQuestion is the one sent and not in the thread yet, remainingFree is null for a Pro user or before it
 * loads, failure is null for the free limit, which locks the input instead,
 * and failureCause is set when the connection is what failed.
 */
@Serializable
internal data class ChatState(
    val conversationId: String?,
    val contextLabel: String?,
    val messages: List<ChatMessageState>,
    val pendingQuestion: String?,
    val suggestions: List<String>,
    val input: String,
    val inputMode: ChatInputMode,
    val cooldownSeconds: Int,
    val remainingFree: Int?,
    val isThinking: Boolean,
    val isAnswering: Boolean,
    val failure: ChatFailure?,
    val failureCause: ConnectionCause?,
    val query: String,
    val hasConversations: Boolean,
    val conversationGroups: List<ConversationGroupState>,
)
