package com.quare.bibleplanner.feature.chat.data.datasource

import com.quare.bibleplanner.core.provider.room.dao.ChatDao
import com.quare.bibleplanner.core.provider.room.entity.ChatConversationEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageQuoteEntity
import com.quare.bibleplanner.core.provider.room.relation.ChatMessageWithQuotes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

internal class FakeChatDao : ChatDao {
    val conversations: MutableStateFlow<List<ChatConversationEntity>> = MutableStateFlow(emptyList())
    val messages: MutableStateFlow<List<ChatMessageEntity>> = MutableStateFlow(emptyList())
    val quotes: MutableStateFlow<List<ChatMessageQuoteEntity>> = MutableStateFlow(emptyList())

    override fun observeConversations(): Flow<List<ChatConversationEntity>> = conversations

    override fun observeMessagesWithQuotes(conversationId: String): Flow<List<ChatMessageWithQuotes>> = combine(
        messages,
        quotes,
    ) { currentMessages, currentQuotes ->
        currentMessages
            .filter { it.conversationId == conversationId }
            .map { message ->
                ChatMessageWithQuotes(
                    message = message,
                    quotes = currentQuotes.filter { it.messageId == message.id },
                )
            }
    }

    override suspend fun upsertConversations(conversations: List<ChatConversationEntity>) {
        val ids = conversations.map(ChatConversationEntity::id).toSet()
        this.conversations.value = this.conversations.value.filterNot { it.id in ids } + conversations
    }

    override suspend fun upsertMessages(messages: List<ChatMessageEntity>) {
        val ids = messages.map(ChatMessageEntity::id).toSet()
        this.messages.value = this.messages.value.filterNot { it.id in ids } + messages
    }

    override suspend fun deleteConversation(conversationId: String) {
        conversations.value = conversations.value.filterNot { it.id == conversationId }
        deleteMessagesOf(conversationId)
    }

    override suspend fun deleteMessage(messageId: String) {
        messages.value = messages.value.filterNot { it.id == messageId }
        deleteOrphanQuotes()
    }

    override suspend fun deleteConversationsNotIn(conversationIds: List<String>) {
        conversations.value = conversations.value.filter { it.id in conversationIds }
        messages.value = messages.value.filter { it.conversationId in conversationIds }
        deleteOrphanQuotes()
    }

    override suspend fun deleteAllConversations() {
        conversations.value = emptyList()
        messages.value = emptyList()
        deleteOrphanQuotes()
    }

    override suspend fun deleteMessagesOf(conversationId: String) {
        messages.value = messages.value.filterNot { it.conversationId == conversationId }
        deleteOrphanQuotes()
    }

    override suspend fun deleteMessagesNotIn(
        conversationId: String,
        messageIds: List<String>,
    ) {
        messages.value = messages.value.filter { it.conversationId != conversationId || it.id in messageIds }
        deleteOrphanQuotes()
    }

    override suspend fun insertQuotes(quotes: List<ChatMessageQuoteEntity>) {
        this.quotes.value += quotes
    }

    override suspend fun deleteQuotesOf(messageId: String) {
        quotes.value = quotes.value.filterNot { it.messageId == messageId }
    }

    // Why: as the table's cascade does, deleting a message deletes its quotes, so saving it again brings none back.
    private fun deleteOrphanQuotes() {
        val messageIds = messages.value.map(ChatMessageEntity::id).toSet()
        quotes.value = quotes.value.filter { it.messageId in messageIds }
    }
}
