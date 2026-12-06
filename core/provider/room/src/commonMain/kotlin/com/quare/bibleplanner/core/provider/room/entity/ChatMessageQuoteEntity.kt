package com.quare.bibleplanner.core.provider.room.entity

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

/*
 * Why: the server sends where an answer quotes Scripture only once, with the answer itself, and doesn't keep it. The
 * ranges live in their own table so that refreshing the message from the server leaves them alone.
 */
@Entity(
    tableName = "chat_message_quotes",
    foreignKeys = [
        ForeignKey(
            entity = ChatMessageEntity::class,
            parentColumns = ["id"],
            childColumns = ["messageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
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
