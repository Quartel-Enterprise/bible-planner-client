package com.quare.bibleplanner.core.aicontentreport.data.mapper

import com.quare.bibleplanner.core.aicontentreport.data.dto.AiContentReportRequestDto
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.aicontentreport.fake.createReport
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AiContentReportRequestMapperTest {
    private val mapper = AiContentReportRequestMapper()

    @Test
    fun `GIVEN a report with a comment WHEN mapping THEN carries every field`() {
        // Given
        val report = createReport(
            source = AiContentSource.DAY_STUDY,
            reference = "Genesis 1-3",
            content = "The study",
            reason = AiContentReportReason.OFFENSIVE,
            comment = "Rude",
        )

        // When
        val request = mapper.map(
            report = report,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            expected = AiContentReportRequestDto(
                source = "day_study",
                reference = "Genesis 1-3",
                reason = "offensive",
                comment = "Rude",
                content = "The study",
                language = "pt-BR",
            ),
            actual = request,
        )
    }

    @Test
    fun `GIVEN each source WHEN mapping THEN uses the name the backend knows`() {
        // Given
        val sources = listOf(AiContentSource.CHAT, AiContentSource.DAY_STUDY, AiContentSource.CHAPTER_STUDY)

        // When
        val names = sources.map { source ->
            mapper
                .map(
                    report = createReport(source = source),
                    language = Language.ENGLISH,
                ).source
        }

        // Then
        assertEquals(
            expected = listOf("ai_chat", "day_study", "chapter_study"),
            actual = names,
        )
    }

    @Test
    fun `GIVEN each reason WHEN mapping THEN uses the name the backend knows`() {
        // Given
        val reasons = listOf(
            AiContentReportReason.OFFENSIVE,
            AiContentReportReason.WRONG,
            AiContentReportReason.OTHER,
        )

        // When
        val names = reasons.map { reason ->
            mapper
                .map(
                    report = createReport(reason = reason),
                    language = Language.ENGLISH,
                ).reason
        }

        // Then
        assertEquals(
            expected = listOf("offensive", "wrong", "other"),
            actual = names,
        )
    }

    @Test
    fun `GIVEN each app language WHEN mapping THEN uses its tag`() {
        // Given
        val languages = listOf(Language.PORTUGUESE_BRAZIL, Language.ENGLISH, Language.SPANISH)

        // When
        val tags = languages.map { language ->
            mapper
                .map(
                    report = createReport(),
                    language = language,
                ).language
        }

        // Then
        assertEquals(
            expected = listOf("pt-BR", "en", "es"),
            actual = tags,
        )
    }

    @Test
    fun `GIVEN references around the limit WHEN mapping THEN only a longer one is cut to 200 characters`() {
        // Given
        val atLimit = "a".repeat(200)
        val references = listOf(atLimit, atLimit + "b")

        // When
        val sent = references.map { reference ->
            mapper
                .map(
                    report = createReport(reference = reference),
                    language = Language.ENGLISH,
                ).reference
        }

        // Then
        assertEquals(
            expected = listOf(atLimit, atLimit),
            actual = sent,
        )
    }

    @Test
    fun `GIVEN a long text WHEN mapping THEN sends the whole of it`() {
        // Given
        val content = "word ".repeat(5_000)

        // When
        val request = mapper.map(
            report = createReport(content = content),
            language = Language.ENGLISH,
        )

        // Then
        assertEquals(
            expected = content,
            actual = request.content,
        )
    }
}
