package com.quare.bibleplanner.feature.daystudy.presentation.factory

import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab
import kotlinx.coroutines.test.runTest
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoadDayStudyReportReferenceImplTest {
    private val originalLocale: Locale = Locale.getDefault()
    private val loadReference = LoadDayStudyReportReferenceImpl()

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN each tab WHEN loading the place THEN names it after the readings`() = runTest {
        // Given
        Locale.setDefault(Locale.forLanguageTag("pt-BR"))

        // When
        val references = DayStudyTab.entries.map { tab ->
            loadReference(
                passageLabel = "Juízes 4–5",
                tab = tab,
            )
        }

        // Then
        assertEquals(
            expected = listOf("Juízes 4–5 (Resumo)", "Juízes 4–5 (Contexto)", "Juízes 4–5 (Perguntas)"),
            actual = references,
        )
    }

    @Test
    fun `GIVEN a day of many readings WHEN loading the place THEN cuts them and keeps the tab`() = runTest {
        // Given
        Locale.setDefault(Locale.forLanguageTag("en-US"))

        // When
        val reference = loadReference(
            passageLabel = "a".repeat(300),
            tab = DayStudyTab.QUESTIONS,
        )

        // Then
        assertEquals(
            expected = "a".repeat(188) + " (Questions)",
            actual = reference,
        )
    }
}
