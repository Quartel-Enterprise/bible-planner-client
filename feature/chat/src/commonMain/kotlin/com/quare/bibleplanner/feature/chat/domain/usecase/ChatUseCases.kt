package com.quare.bibleplanner.feature.chat.domain.usecase

import com.quare.bibleplanner.core.aicontentreport.domain.usecase.ObserveReportedAiContent

data class ChatUseCases(
    val observeConversations: ObserveChatConversationsUseCase,
    val observeMessages: ObserveChatMessagesUseCase,
    val observeQuota: ObserveChatQuotaUseCase,
    val syncRemoteChanges: SyncChatRemoteChangesUseCase,
    val refreshConversations: RefreshChatConversationsUseCase,
    val loadMessages: LoadChatMessagesUseCase,
    val refreshQuota: RefreshChatQuotaUseCase,
    val renameConversation: RenameChatConversationUseCase,
    val deleteConversation: DeleteChatConversationUseCase,
    val getSuggestions: GetChatSuggestions,
    val observeDraft: ObserveChatDraftUseCase,
    val getContext: GetChatContext,
    val observeReportedAiContent: ObserveReportedAiContent,
)
