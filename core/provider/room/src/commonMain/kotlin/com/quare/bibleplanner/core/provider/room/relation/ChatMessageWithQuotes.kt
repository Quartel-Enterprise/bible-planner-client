package com.quare.bibleplanner.core.provider.room.relation

import androidx.room3.Embedded
import androidx.room3.Relation
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageQuoteEntity

data class ChatMessageWithQuotes(
    @Embedded val message: ChatMessageEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["messageId"],
    )
    val quotes: List<ChatMessageQuoteEntity>,
)
