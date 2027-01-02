package com.quare.bibleplanner.windows.bridge.screen.chat

import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatConversationBucket
import com.quare.bibleplanner.feature.chat.presentation.model.ChatConversationGroupUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.feature.chat.presentation.model.ChatMessageUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiAction
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiEvent
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState
import com.quare.bibleplanner.windows.bridge.screen.account.toState
import com.quare.bibleplanner.windows.bridge.screen.connection.toState
import kotlinx.datetime.number

internal class ChatMapper {
    fun mapState(state: ChatUiState): ChatState = ChatState(
        conversationId = state.activeConversationId,
        contextLabel = state.contextLabel,
        messages = state.messages.map(::mapMessage),
        pendingQuestion = state.visiblePendingQuestion,
        suggestions = state.suggestions,
        input = state.input,
        inputMode = state.inputMode,
        cooldownSeconds = state.cooldownSeconds,
        remainingFree = state.quota?.remainingFree,
        isThinking = state.isThinking,
        isAnswering = state.isAnswering,
        failure = when (state.failure) {
            null, ChatSendFailureModel.LimitReached -> null

            is ChatSendFailureModel.RateLimited -> ChatFailure.RateLimited

            is ChatSendFailureModel.Connection,
            ChatSendFailureModel.ConversationGone,
            ChatSendFailureModel.Generic,
            -> ChatFailure.Generic
        },
        failureCause = (state.failure as? ChatSendFailureModel.Connection)?.cause?.toState(),
        query = state.history.query,
        hasConversations = state.history.hasConversations,
        conversationGroups = state.history.groups.map(::mapGroup),
    )

    /*
     * Why: empty for going back, which the ViewModel leaves to its UI, and for a question it wouldn't take, such as the
     * second of a double click: setting its text would bring back as a draft what was just sent.
     */
    fun mapEvent(
        event: ChatEvent,
        state: ChatUiState,
    ): List<ChatUiEvent> = when (event) {
        is ChatEvent.ChangeInput -> listOf(ChatUiEvent.OnInputChanged(event.text))

        is ChatEvent.Send -> if (state.isAnswering || state.inputMode != ChatInputMode.ENABLED) {
            emptyList()
        } else {
            listOf(
                ChatUiEvent.OnInputChanged(event.text),
                ChatUiEvent.OnSendClick,
            )
        }

        is ChatEvent.AskSuggestion -> listOf(ChatUiEvent.OnSuggestionClick(event.text))

        ChatEvent.Retry -> listOf(ChatUiEvent.OnRetryClick)

        ChatEvent.Subscribe -> listOf(ChatUiEvent.OnSubscribeClick)

        ChatEvent.OpenHistory -> listOf(
            ChatUiEvent.OnHistoryClick,
            ChatUiEvent.OnHistoryDismiss,
        )

        is ChatEvent.Search -> listOf(ChatUiEvent.OnHistoryQueryChanged(event.query))

        ChatEvent.StartConversation -> listOf(ChatUiEvent.OnNewConversationClick)

        is ChatEvent.OpenConversation -> listOf(ChatUiEvent.OnConversationClick(event.id))

        is ChatEvent.RenameConversation -> listOf(
            ChatUiEvent.OnRenameConversationClick(event.id),
            ChatUiEvent.OnRenameDraftChanged(event.title),
            ChatUiEvent.OnRenameConfirm,
        )

        is ChatEvent.DeleteConversation -> listOf(
            ChatUiEvent.OnDeleteConversationClick(event.id),
            ChatUiEvent.OnDeleteConfirm,
        )

        ChatEvent.Back -> emptyList()
    }

    fun mapAction(action: ChatUiAction): ChatAction = when (action) {
        ChatUiAction.ScrollToBottom -> ChatAction.ScrollToEnd
    }

    private fun mapMessage(message: ChatMessageUiModel): ChatMessageState = ChatMessageState(
        id = message.id,
        text = message.text,
        quotes = message.quotes.map { quote ->
            ChatQuoteState(
                start = quote.start,
                end = quote.end,
            )
        },
        isFromUser = message.isFromUser,
        isStreaming = message.isStreaming,
        isFailed = message.isFailed,
    )

    private fun mapGroup(group: ChatConversationGroupUiModel): ConversationGroupState {
        val month = group.bucket as? ChatConversationBucket.InMonth
        return ConversationGroupState(
            kind = when (group.bucket) {
                ChatConversationBucket.Today -> ConversationGroupKind.Today
                ChatConversationBucket.Yesterday -> ConversationGroupKind.Yesterday
                ChatConversationBucket.LastSevenDays -> ConversationGroupKind.LastSevenDays
                is ChatConversationBucket.InMonth -> ConversationGroupKind.Month
            },
            month = month?.month?.number,
            year = month?.year,
            conversations = group.conversations.map { conversation ->
                ConversationState(
                    id = conversation.id,
                    title = conversation.title,
                    preview = conversation.preview,
                    lastActive = conversation.relativeTime.toState(),
                    isActive = conversation.isActive,
                )
            },
        )
    }
}
