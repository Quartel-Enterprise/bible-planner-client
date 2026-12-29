package com.quare.bibleplanner.feature.daystudy.presentation.mapper

import com.quare.bibleplanner.core.daystudy.domain.model.QaModel
import com.quare.bibleplanner.feature.daystudy.fake.dayStudyModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DayStudyReportTextMapperTest {
    @Test
    fun `GIVEN a study WHEN reporting the summary THEN it has the overview and the chapters and the takeaways`() {
        // Given
        val study = dayStudyModel

        // When
        val text = study.toReportText(DayStudyTab.SUMMARY)

        // Then
        assertEquals(
            expected =
                """
                Creation and the garden

                Genesis 1: Six days of creation
                Genesis 2: The garden of Eden

                God creates with purpose
                Rest is holy
                """.trimIndent(),
            actual = text,
        )
    }

    @Test
    fun `GIVEN a study WHEN reporting the context THEN it has the body and the facts`() {
        // Given
        val study = dayStudyModel

        // When
        val text = study.toReportText(DayStudyTab.CONTEXT)

        // Then
        assertEquals(
            expected =
                """
                Written for Israel in the wilderness

                Author: Moses
                Period: Bronze Age
                """.trimIndent(),
            actual = text,
        )
    }

    @Test
    fun `GIVEN a study WHEN reporting the questions THEN it has each question with its answer`() {
        // Given
        val study = dayStudyModel.copy(
            commonQuestions = dayStudyModel.commonQuestions + QaModel(
                question = "Where was Eden?",
                answer = "The text places it in the east",
            ),
        )

        // When
        val text = study.toReportText(DayStudyTab.QUESTIONS)

        // Then
        assertEquals(
            expected =
                """
                Why six days?
                A pattern for work and rest

                Where was Eden?
                The text places it in the east
                """.trimIndent(),
            actual = text,
        )
    }

    @Test
    fun `GIVEN a study without chapter summaries WHEN reporting the summary THEN it leaves no blank gap`() {
        // Given
        val study = dayStudyModel.copy(chapterSummaries = emptyList())

        // When
        val text = study.toReportText(DayStudyTab.SUMMARY)

        // Then
        assertEquals(
            expected = "Creation and the garden\n\nGod creates with purpose\nRest is holy",
            actual = text,
        )
    }

    @Test
    fun `GIVEN a study without facts WHEN reporting the context THEN it is only the body`() {
        // Given
        val study = dayStudyModel.copy(context = dayStudyModel.context.copy(facts = emptyList()))

        // When
        val text = study.toReportText(DayStudyTab.CONTEXT)

        // Then
        assertEquals(
            expected = "Written for Israel in the wilderness",
            actual = text,
        )
    }
}
