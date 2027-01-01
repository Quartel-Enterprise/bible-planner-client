package com.quare.bibleplanner.feature.chat.data.mapper

import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.feature.chat.data.dto.ChatChapterRequestDto
import com.quare.bibleplanner.feature.chat.data.dto.ChatContextRequestDto
import com.quare.bibleplanner.feature.chat.data.dto.ChatPassageRequestDto
import com.quare.bibleplanner.feature.chat.domain.model.ChatPlanDayModel

internal class ChatContextRequestMapper(
    private val bookIdWireNameMapper: BookIdWireNameMapper,
) {
    fun map(
        passages: List<PassageModel>,
        version: String,
        planDay: ChatPlanDayModel?,
    ): ChatContextRequestDto = ChatContextRequestDto(
        type = DAY_READING_TYPE,
        version = version,
        passages = passages.map(::mapPassage),
        dayNumber = planDay?.dayNumber,
        weekNumber = planDay?.weekNumber,
        readingPlanType = planDay?.readingPlanType,
    )

    private fun mapPassage(passage: PassageModel): ChatPassageRequestDto = ChatPassageRequestDto(
        book = bookIdWireNameMapper.map(passage.bookId),
        chapters = passage.chapters.map { chapter ->
            ChatChapterRequestDto(
                number = chapter.number,
                startVerse = chapter.startVerse,
                endVerse = chapter.endVerse,
            )
        },
    )

    private companion object {
        const val DAY_READING_TYPE = "day_reading"
    }
}
