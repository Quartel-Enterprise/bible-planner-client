package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.feature.chat.domain.model.ChatContextModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel

private const val DAY_THREAD_KEY_PREFIX = "day"
private const val CHAPTER_THREAD_KEY_PREFIX = "chapter"

internal fun ChatContextModel.isReadingOf(conversation: ChatConversationModel): Boolean = if (planDay != null) {
    conversation.planDay == planDay
} else {
    chapter != null && conversation.planDay == null && conversation.chapter == chapter
}

internal fun List<ChatConversationModel>.findLatestOf(reading: ChatContextModel): ChatConversationModel? =
    filter(reading::isReadingOf).maxByOrNull(ChatConversationModel::updatedAt)

internal fun ChatContextModel.getThreadKeyOrNull(): String? = planDay?.let { day ->
    "$DAY_THREAD_KEY_PREFIX:${day.readingPlanType}:${day.weekNumber}:${day.dayNumber}"
} ?: chapter?.let { location ->
    "$CHAPTER_THREAD_KEY_PREFIX:${location.bookId.name}:${location.chapterNumber}"
}
