package com.quare.bibleplanner.feature.chapterstudy.presentation.mapper

import com.quare.bibleplanner.core.chapterstudy.domain.model.KeyVerseModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.OutlineSectionModel
import com.quare.bibleplanner.core.chapterstudy.testing.createChapterStudy
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ChapterStudyReportTextMapperTest {
    private val fullStudy = createChapterStudy()
    private val emptyStudy = fullStudy.copy(
        summary = "Summary",
        context = "",
        outline = emptyList(),
        peopleAndPlaces = emptyList(),
        keyVerse = null,
        crossReferences = emptyList(),
        reflectionQuestions = emptyList(),
    )

    @Test
    fun `GIVEN a whole study WHEN reporting it THEN it has every section but the cross references`() {
        // Given
        val study = fullStudy.copy(reflectionQuestions = listOf("Where do you doubt?", "Whom do you blame?"))

        // When
        val text = study.toReportText()

        // Then
        assertEquals(
            expected =
                """
                The serpent leads the woman to doubt the word of God.

                Chapter 3 explains where sin and death come from.

                1-7: The temptation and the fall
                8-24: The judgement of God

                The serpent, Eve, Garden of Eden

                15: The first promise of the Redeemer

                Where do you doubt?
                Whom do you blame?
                """.trimIndent(),
            actual = text,
        )
    }

    @Test
    fun `GIVEN an outline section of one verse WHEN reporting the study THEN it shows that verse once`() {
        // Given
        val study = emptyStudy.copy(
            outline = listOf(
                OutlineSectionModel(
                    startVerse = 3,
                    endVerse = 3,
                    title = "The light",
                ),
            ),
        )

        // When
        val text = study.toReportText()

        // Then
        assertEquals(
            expected = "Summary\n\n3: The light",
            actual = text,
        )
    }

    @Test
    fun `GIVEN a key verse that spans verses WHEN reporting the study THEN its note has the range`() {
        // Given
        val study = emptyStudy.copy(
            keyVerse = KeyVerseModel(
                startVerse = 14,
                endVerse = 15,
                note = "The first promise",
            ),
        )

        // When
        val text = study.toReportText()

        // Then
        assertEquals(
            expected = "Summary\n\n14-15: The first promise",
            actual = text,
        )
    }

    @Test
    fun `GIVEN a study with empty sections WHEN reporting it THEN they leave no blank gap`() {
        // Given
        val study = emptyStudy.copy(reflectionQuestions = listOf("Where do you doubt?"))

        // When
        val text = study.toReportText()

        // Then
        assertEquals(
            expected = "Summary\n\nWhere do you doubt?",
            actual = text,
        )
    }
}
