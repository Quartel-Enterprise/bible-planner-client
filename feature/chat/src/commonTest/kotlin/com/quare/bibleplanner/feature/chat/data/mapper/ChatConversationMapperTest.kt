package com.quare.bibleplanner.feature.chat.data.mapper

import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.daystudy.domain.mapper.WireNameBookIdMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.chat.data.dto.ChatConversationDto
import com.quare.bibleplanner.feature.chat.domain.model.ChatPlanDayModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ChatConversationMapperTest {
    private val mapper = ChatConversationMapper(WireNameBookIdMapper(BookIdWireNameMapper()))

    @Test
    fun `GIVEN a context carrying its plan day WHEN mapping THEN the day is read`() {
        // Given
        val conversation = dto(context = context(withPlanDay = true))

        // When
        val model = mapper.map(conversation)

        // Then
        assertEquals("Gênesis 4-7", model.contextLabel)
        assertEquals(
            ChatPlanDayModel(
                dayNumber = 2,
                weekNumber = 1,
                readingPlanType = "CHRONOLOGICAL",
            ),
            model.planDay,
        )
    }

    @Test
    fun `GIVEN a context frozen before the plan day existed WHEN mapping THEN the day is null`() {
        // Given
        val conversation = dto(context = context(withPlanDay = false))

        // When
        val model = mapper.map(conversation)

        // Then
        assertEquals("Gênesis 4-7", model.contextLabel)
        assertNull(model.planDay)
    }

    @Test
    fun `GIVEN a half-given plan day WHEN mapping THEN it is treated as none`() {
        // Given
        val partial = buildJsonObject {
            put("label", "Gênesis 4-7")
            put("day_number", 2)
        }
        val conversation = dto(context = partial)

        // When
        val model = mapper.map(conversation)

        // Then
        assertNull(model.planDay)
    }

    @Test
    fun `GIVEN a context-free conversation WHEN mapping THEN label and day are null`() {
        // Given
        val conversation = dto(context = null)

        // When
        val model = mapper.map(conversation)

        // Then
        assertNull(model.contextLabel)
        assertNull(model.planDay)
    }

    @Test
    fun `GIVEN a null title WHEN mapping THEN it becomes empty instead of failing`() {
        // Given
        val conversation = dto(
            context = null,
            title = null,
        )

        // When
        val model = mapper.map(conversation)

        // Then
        assertEquals("", model.title)
    }

    @Test
    fun `GIVEN a context of one whole chapter with null keys WHEN mapping THEN the chapter is read`() {
        // Given
        val conversation =
            dto(
                context = parse(
                    """{"label":"Genesis 40","day_number":null,"week_number":null,"reading_plan_type":null,
"passages":[{"book":"GENESIS","chapters":[{"number":40,"start_verse":null,"end_verse":null}]}]}""",
                ),
            )

        // When
        val model = mapper.map(conversation)

        // Then
        assertEquals(
            expected = ChapterLocationModel(
                bookId = BookId.GEN,
                chapterNumber = 40,
            ),
            actual = model.chapter,
        )
        assertNull(model.planDay)
    }

    @Test
    fun `GIVEN a context of one whole chapter without the optional keys WHEN mapping THEN the chapter is read`() {
        // Given
        val conversation = dto(context = parse("""{"passages":[{"book":"JUDE","chapters":[{"number":1}]}]}"""))

        // When
        val model = mapper.map(conversation)

        // Then
        assertEquals(
            expected = ChapterLocationModel(
                bookId = BookId.JUD,
                chapterNumber = 1,
            ),
            actual = model.chapter,
        )
    }

    @Test
    fun `GIVEN a plan day that reads one chapter WHEN mapping THEN it has the day and no chapter`() {
        // Given
        val conversation =
            dto(
                context = parse(
                    """{"day_number":2,"week_number":1,"reading_plan_type":"CHRONOLOGICAL",
"passages":[{"book":"GENESIS","chapters":[{"number":40,"start_verse":null,"end_verse":null}]}]}""",
                ),
            )

        // When
        val model = mapper.map(conversation)

        // Then
        assertEquals(
            expected = 2,
            actual = model.planDay?.dayNumber,
        )
        assertNull(model.chapter)
    }

    @Test
    fun `GIVEN contexts of more or less than one whole chapter WHEN mapping THEN they have no chapter`() {
        // Given
        val contexts = listOf(
            parse("""{"passages":[{"book":"GENESIS","chapters":[{"number":40},{"number":41}]}]}"""),
            parse(
                """{"passages":[{"book":"GENESIS","chapters":[{"number":40}]},
{"book":"EXODUS","chapters":[{"number":40}]}]}""",
            ),
            parse("""{"passages":[{"book":"GENESIS","chapters":[{"number":40,"start_verse":1,"end_verse":8}]}]}"""),
            parse("""{"passages":[{"book":"GENESIS","chapters":[{"number":40,"start_verse":9,"end_verse":null}]}]}"""),
            parse("""{"passages":[{"book":"GENESIS","chapters":[{"number":40,"start_verse":null,"end_verse":8}]}]}"""),
            parse("""{"passages":[{"book":"GENESIS","chapters":[]}]}"""),
            parse("""{"passages":[]}"""),
        )

        // When
        val chapters = contexts.map { context -> mapper.map(dto(context = context)).chapter }

        // Then
        assertEquals(
            expected = List(contexts.size) { null },
            actual = chapters,
        )
    }

    @Test
    fun `GIVEN contexts of an unknown shape WHEN mapping THEN they have no chapter`() {
        // Given
        val contexts = listOf(
            parse("""{"label":"Gênesis 40"}"""),
            parse("""{"passages":null}"""),
            parse("""{"passages":"GENESIS 40"}"""),
            parse("""{"passages":{"book":"GENESIS"}}"""),
            parse("""{"passages":["GENESIS"]}"""),
            parse("""{"passages":[{"book":"GENESIS"}]}"""),
            parse("""{"passages":[{"book":"GENESIS","chapters":[40]}]}"""),
            parse("""{"passages":[{"chapters":[{"number":40}]}]}"""),
            parse("""{"passages":[{"book":"ENOCH","chapters":[{"number":40}]}]}"""),
            parse("""{"passages":[{"book":null,"chapters":[{"number":40}]}]}"""),
            parse("""{"passages":[{"book":"GENESIS","chapters":[{}]}]}"""),
            parse("""{"passages":[{"book":"GENESIS","chapters":[{"number":null}]}]}"""),
        )

        // When
        val chapters = contexts.map { context -> mapper.map(dto(context = context)).chapter }

        // Then
        assertEquals(
            expected = List(contexts.size) { null },
            actual = chapters,
        )
    }

    @Test
    fun `GIVEN a book that is not text WHEN mapping THEN the conversation has no chapter`() {
        // Given
        val conversation =
            dto(context = parse("""{"passages":[{"book":{"id":"GENESIS"},"chapters":[{"number":40}]}]}"""))

        // When
        val model = mapper.map(conversation)

        // Then
        assertNull(model.chapter)
    }

    @Test
    fun `GIVEN a chapter number that is not a number WHEN mapping THEN the conversation has no chapter`() {
        // Given
        val conversation = dto(context = parse("""{"passages":[{"book":"GENESIS","chapters":[{"number":[40]}]}]}"""))

        // When
        val model = mapper.map(conversation)

        // Then
        assertNull(model.chapter)
    }

    private fun parse(context: String): JsonObject = Json.parseToJsonElement(context).jsonObject

    private fun context(withPlanDay: Boolean): JsonObject = buildJsonObject {
        put("label", "Gênesis 4-7")
        put("version", "ACF")
        if (withPlanDay) {
            put("day_number", 2)
            put("week_number", 1)
            put("reading_plan_type", "CHRONOLOGICAL")
        }
    }

    private fun dto(
        context: JsonObject?,
        title: String? = "Caim e Abel",
    ): ChatConversationDto = ChatConversationDto(
        id = "conversation-1",
        title = title,
        preview = "Por que Caim matou Abel?",
        contextType = context?.let { "day_reading" },
        context = context,
        updatedAt = "2026-08-14T12:00:00Z",
    )
}
