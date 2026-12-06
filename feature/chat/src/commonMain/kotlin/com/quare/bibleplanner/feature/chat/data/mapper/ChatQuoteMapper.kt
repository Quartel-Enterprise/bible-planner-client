package com.quare.bibleplanner.feature.chat.data.mapper

import com.quare.bibleplanner.core.provider.room.entity.ChatMessageQuoteEntity
import com.quare.bibleplanner.feature.chat.data.dto.ChatQuoteDto
import com.quare.bibleplanner.feature.chat.domain.model.ChatQuoteModel

internal class ChatQuoteMapper {
    // Why: the quotations only change how an answer looks, so one the server sent incomplete is left out.
    fun map(dtos: List<ChatQuoteDto>?): List<ChatQuoteModel> = dtos.orEmpty().mapNotNull { dto ->
        ChatQuoteModel(
            start = dto.start ?: return@mapNotNull null,
            end = dto.end ?: return@mapNotNull null,
            reference = dto.reference,
        )
    }

    fun mapEntities(entities: List<ChatMessageQuoteEntity>): List<ChatQuoteModel> = entities
        .sortedBy(ChatMessageQuoteEntity::position)
        .map { entity ->
            ChatQuoteModel(
                start = entity.startIndex,
                end = entity.endIndex,
                reference = entity.reference,
            )
        }

    fun mapModels(
        messageId: String,
        quotes: List<ChatQuoteModel>,
    ): List<ChatMessageQuoteEntity> = quotes.mapIndexed { position, quote ->
        ChatMessageQuoteEntity(
            id = 0,
            messageId = messageId,
            position = position,
            startIndex = quote.start,
            endIndex = quote.end,
            reference = quote.reference,
        )
    }
}
