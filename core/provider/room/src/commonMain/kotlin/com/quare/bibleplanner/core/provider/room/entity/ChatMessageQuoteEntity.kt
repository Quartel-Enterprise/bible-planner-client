package com.quare.bibleplanner.core.provider.room.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/*
 * Why: the server sends where an answer quotes Scripture only once, with the answer itself, and doesn't keep it. The
 * ranges live in their own table, with no foreign key on purpose: a refresh replaces the messages with a snapshot of
 * the server's, which can be older than an answer just saved, and a cascade would lose ranges nothing can bring back.
 * They go only when the message itself is deleted (ChatDao.deleteMessageWithQuotes and the two below it).
 */
@Entity(
    tableName = "chat_message_quotes",
    indices = [Index("messageId")],
)
data class ChatMessageQuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val messageId: String,
    val position: Int,
    val startIndex: Int,
    val endIndex: Int,
    val reference: String?,
)
