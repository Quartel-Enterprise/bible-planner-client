package com.quare.bibleplanner.feature.chat.data.datasource

import com.quare.bibleplanner.core.provider.room.dao.ChatDao
import com.quare.bibleplanner.feature.chat.data.mapper.ChatEntityMapper
import com.quare.bibleplanner.feature.chat.data.mapper.ChatQuoteMapper
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatMessageModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ChatLocalDataSourceImpl(
    private val chatDao: ChatDao,
    private val mapper: ChatEntityMapper,
    private val quoteMapper: ChatQuoteMapper,
) : ChatLocalDataSource {
    override fun observeConversations(): Flow<List<ChatConversationModel>> = chatDao
        .observeConversations()
        .map { entities -> entities.map(mapper::mapConversation) }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessageModel>> = chatDao
        .observeMessagesWithQuotes(conversationId)
        .map { rows ->
            rows.map { row ->
                mapper.mapMessage(
                    entity = row.message,
                    quotes = quoteMapper.mapEntities(row.quotes),
                )
            }
        }

    override suspend fun replaceConversations(conversations: List<ChatConversationModel>) {
        chatDao.replaceConversations(conversations.map(mapper::mapConversation))
    }

    override suspend fun saveConversation(conversation: ChatConversationModel) {
        chatDao.upsertConversations(listOf(mapper.mapConversation(conversation)))
    }

    override suspend fun replaceMessages(
        conversationId: String,
        messages: List<ChatMessageModel>,
    ) {
        chatDao.replaceMessages(
            conversationId = conversationId,
            messages = messages.map { message ->
                mapper.mapMessage(
                    conversationId = conversationId,
                    model = message,
                )
            },
        )
    }

    override suspend fun saveMessage(
        conversationId: String,
        message: ChatMessageModel,
    ) {
        chatDao.upsertMessages(
            listOf(
                mapper.mapMessage(
                    conversationId = conversationId,
                    model = message,
                ),
            ),
        )
    }

    override suspend fun saveAnswer(
        conversationId: String,
        message: ChatMessageModel,
    ) {
        chatDao.saveMessageWithQuotes(
            message = mapper.mapMessage(
                conversationId = conversationId,
                model = message,
            ),
            quotes = quoteMapper.mapModels(
                messageId = message.id,
                quotes = message.quotes,
            ),
        )
    }

    override suspend fun deleteMessage(messageId: String) {
        chatDao.deleteMessageWithQuotes(messageId)
    }

    override suspend fun deleteConversation(conversationId: String) {
        chatDao.deleteConversationWithQuotes(conversationId)
    }

    override suspend fun deleteAll() {
        chatDao.deleteAll()
    }
}
