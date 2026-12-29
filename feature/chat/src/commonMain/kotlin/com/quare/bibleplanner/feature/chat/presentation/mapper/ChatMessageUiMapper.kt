package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.feature.chat.domain.model.ChatMessageModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatQuoteModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatRoleModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatMessageUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatQuoteUiModel

class ChatMessageUiMapper {
    fun map(
        messages: List<ChatMessageModel>,
        reportedContents: Set<String>,
    ): List<ChatMessageUiModel> = messages
        .distinctBy(ChatMessageModel::id)
        .filterNot { message -> message.isStreaming && message.content.isEmpty() }
        .map { message ->
            ChatMessageUiModel(
                id = message.id,
                text = message.content,
                quotes = message.toQuotes(),
                isFromUser = message.role == ChatRoleModel.USER,
                isStreaming = message.isStreaming,
                isFailed = message.isFailed,
                isReported = message.role != ChatRoleModel.USER && message.content in reportedContents,
            )
        }

    /*
     * Why: the quotations are kept on this device while the text can be refreshed from the server, and the UIs cut
     * the text at them: one that falls outside the text, runs backwards, cuts a character or starts before the
     * previous one ended is dropped, and the rest stays.
     */
    private fun ChatMessageModel.toQuotes(): List<ChatQuoteUiModel> {
        var previousEnd = 0
        return quotes
            .sortedBy(ChatQuoteModel::start)
            .mapNotNull { quote ->
                val fits = quote.start >= previousEnd &&
                    quote.start < quote.end &&
                    quote.end <= content.length &&
                    !content.isInsideCharacter(quote.start) &&
                    !content.isInsideCharacter(quote.end)
                if (!fits) return@mapNotNull null
                previousEnd = quote.end
                ChatQuoteUiModel(
                    start = quote.start,
                    end = quote.end,
                )
            }
    }

    // Why: the offsets count UTF-16 units, and one in the middle of a character of two would cut it in half.
    private fun String.isInsideCharacter(index: Int): Boolean =
        index in 1..<length && this[index - 1].isHighSurrogate() && this[index].isLowSurrogate()

    fun isThinking(messages: List<ChatMessageModel>): Boolean = messages.any { message ->
        message.isStreaming && message.content.isEmpty()
    }
}
