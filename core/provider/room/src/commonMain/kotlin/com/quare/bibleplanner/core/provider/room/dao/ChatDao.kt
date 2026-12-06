package com.quare.bibleplanner.core.provider.room.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.quare.bibleplanner.core.provider.room.entity.ChatConversationEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageQuoteEntity
import com.quare.bibleplanner.core.provider.room.relation.ChatMessageWithQuotes
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_conversations ORDER BY updatedAtEpochMillis DESC")
    fun observeConversations(): Flow<List<ChatConversationEntity>>

    // Why: one read for a message and its quotes, so an answer never shows up a moment before them.
    @Transaction
    @Query(
        // Why: isFromUser breaks ties so on equal timestamps the question comes before its answer.
        "SELECT * FROM chat_messages WHERE conversationId = :conversationId " +
            "ORDER BY createdAtEpochMillis ASC, isFromUser DESC, id ASC",
    )
    fun observeMessagesWithQuotes(conversationId: String): Flow<List<ChatMessageWithQuotes>>

    @Upsert
    suspend fun upsertConversations(conversations: List<ChatConversationEntity>)

    @Upsert
    suspend fun upsertMessages(messages: List<ChatMessageEntity>)

    @Query("DELETE FROM chat_conversations WHERE id = :conversationId")
    suspend fun deleteConversation(conversationId: String)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("DELETE FROM chat_conversations WHERE id NOT IN (:conversationIds)")
    suspend fun deleteConversationsNotIn(conversationIds: List<String>)

    @Query("DELETE FROM chat_conversations")
    suspend fun deleteAllConversations()

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesOf(conversationId: String)

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId AND id NOT IN (:messageIds)")
    suspend fun deleteMessagesNotIn(
        conversationId: String,
        messageIds: List<String>,
    )

    @Transaction
    suspend fun replaceConversations(conversations: List<ChatConversationEntity>) {
        if (conversations.isEmpty()) {
            deleteAllConversations()
            return
        }
        deleteConversationsNotIn(conversations.map(ChatConversationEntity::id))
        upsertConversations(conversations)
    }

    @Transaction
    suspend fun replaceMessages(
        conversationId: String,
        messages: List<ChatMessageEntity>,
    ) {
        if (messages.isEmpty()) {
            deleteMessagesOf(conversationId)
            return
        }
        deleteMessagesNotIn(
            conversationId = conversationId,
            messageIds = messages.map(ChatMessageEntity::id),
        )
        upsertMessages(messages)
    }

    @Insert
    suspend fun insertQuotes(quotes: List<ChatMessageQuoteEntity>)

    @Query("DELETE FROM chat_message_quotes WHERE messageId = :messageId")
    suspend fun deleteQuotesOf(messageId: String)

    @Query(
        "DELETE FROM chat_message_quotes WHERE messageId IN " +
            "(SELECT id FROM chat_messages WHERE conversationId = :conversationId)",
    )
    suspend fun deleteQuotesOfConversation(conversationId: String)

    @Query("DELETE FROM chat_message_quotes")
    suspend fun deleteAllQuotes()

    // Why: the quotes have no foreign key (see ChatMessageQuoteEntity), so a message deleted for good takes them here.
    @Transaction
    suspend fun deleteMessageWithQuotes(messageId: String) {
        deleteQuotesOf(messageId)
        deleteMessage(messageId)
    }

    @Transaction
    suspend fun deleteConversationWithQuotes(conversationId: String) {
        deleteQuotesOfConversation(conversationId)
        deleteConversation(conversationId)
    }

    // Why: the quotes get their ids and their message here, so the ones passed in are ignored.
    @Transaction
    suspend fun replaceQuotes(
        messageId: String,
        quotes: List<ChatMessageQuoteEntity>,
    ) {
        deleteQuotesOf(messageId)
        insertQuotes(
            quotes.map { quote ->
                quote.copy(
                    id = 0,
                    messageId = messageId,
                )
            },
        )
    }

    // Why: the quotes come once, with the answer; saved apart from it, a write cut in between would lose them for good.
    @Transaction
    suspend fun saveMessageWithQuotes(
        message: ChatMessageEntity,
        quotes: List<ChatMessageQuoteEntity>,
    ) {
        upsertMessages(listOf(message))
        replaceQuotes(
            messageId = message.id,
            quotes = quotes,
        )
    }

    @Transaction
    suspend fun deleteAll() {
        deleteAllQuotes()
        deleteAllConversations()
    }
}
