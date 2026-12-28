package com.quare.bibleplanner.feature.chat.data.mapper

import com.quare.bibleplanner.core.daystudy.domain.mapper.WireNameBookIdMapper
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.chat.data.dto.ChatConversationDto
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatPlanDayModel
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlin.time.Clock
import kotlin.time.Instant

internal class ChatConversationMapper(
    private val wireNameBookIdMapper: WireNameBookIdMapper,
) {
    fun map(dto: ChatConversationDto): ChatConversationModel {
        val planDay = dto.context?.getPlanDay()
        return ChatConversationModel(
            id = dto.id,
            title = dto.title.orEmpty(),
            preview = dto.preview,
            contextLabel = dto.context?.getText(LABEL_KEY),
            planDay = planDay,
            chapter = if (planDay == null) dto.context?.getWholeChapter() else null,
            updatedAt = Instant.parse(dto.updatedAt),
        )
    }

    private fun JsonObject.getPlanDay(): ChatPlanDayModel? = ChatPlanDayModel(
        dayNumber = getNumber(DAY_NUMBER_KEY) ?: return null,
        weekNumber = getNumber(WEEK_NUMBER_KEY) ?: return null,
        readingPlanType = getText(READING_PLAN_TYPE_KEY) ?: return null,
    )

    private fun JsonObject.getWholeChapter(): ChapterLocationModel? {
        val passage = getSingleObject(PASSAGES_KEY) ?: return null
        val chapter = passage.getSingleObject(CHAPTERS_KEY) ?: return null
        if (chapter.getNumber(START_VERSE_KEY) != null || chapter.getNumber(END_VERSE_KEY) != null) return null
        return ChapterLocationModel(
            bookId = passage.getText(BOOK_KEY)?.let(wireNameBookIdMapper::mapOrNull) ?: return null,
            chapterNumber = chapter.getNumber(CHAPTER_NUMBER_KEY) ?: return null,
        )
    }

    // Why: safe casts, so a row whose context has another shape loses its chapter instead of failing the whole refresh.
    private fun JsonObject.getSingleObject(key: String): JsonObject? =
        (get(key) as? JsonArray)?.singleOrNull() as? JsonObject

    private fun JsonObject.getText(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.getNumber(key: String): Int? = (get(key) as? JsonPrimitive)?.intOrNull

    fun map(
        conversationId: String,
        title: String,
        preview: String,
        contextLabel: String?,
        planDay: ChatPlanDayModel?,
        chapter: ChapterLocationModel?,
    ): ChatConversationModel = ChatConversationModel(
        id = conversationId,
        title = title,
        preview = preview,
        contextLabel = contextLabel,
        planDay = planDay,
        chapter = chapter,
        updatedAt = Clock.System.now(),
    )

    private companion object {
        const val LABEL_KEY = "label"
        const val DAY_NUMBER_KEY = "day_number"
        const val WEEK_NUMBER_KEY = "week_number"
        const val READING_PLAN_TYPE_KEY = "reading_plan_type"
        const val PASSAGES_KEY = "passages"
        const val BOOK_KEY = "book"
        const val CHAPTERS_KEY = "chapters"
        const val CHAPTER_NUMBER_KEY = "number"
        const val START_VERSE_KEY = "start_verse"
        const val END_VERSE_KEY = "end_verse"
    }
}
