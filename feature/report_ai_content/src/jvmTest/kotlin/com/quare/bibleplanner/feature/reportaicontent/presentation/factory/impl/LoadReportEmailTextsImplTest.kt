package com.quare.bibleplanner.feature.reportaicontent.presentation.factory.impl

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportEmailTexts
import kotlinx.coroutines.test.runTest
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoadReportEmailTextsImplTest {
    private val originalLocale: Locale = Locale.getDefault()
    private lateinit var loadTexts: LoadReportEmailTextsImpl

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN a report in English WHEN loading the texts THEN names everything in English`() = runTest {
        // Given
        prepareScenario(languageTag = "en-US")
        val state = state()

        // When
        val texts = loadTexts(state)

        // Then
        assertEquals(
            expected = ReportEmailTexts(
                subject = "AI content report",
                placeLabel = "Where",
                place = "Daily study, Genesis 1-3",
                reasonLabel = "Reason",
                reason = "Wrong about the Bible",
                commentLabel = "Comment",
                contentLabel = "What the AI wrote",
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN a report in pt-BR WHEN loading the texts THEN names everything in pt-BR`() = runTest {
        // Given
        prepareScenario(languageTag = "pt-BR")
        val state = state()

        // When
        val texts = loadTexts(state)

        // Then
        assertEquals(
            expected = ReportEmailTexts(
                subject = "Denúncia de conteúdo da IA",
                placeLabel = "Onde",
                place = "Estudo do dia, Genesis 1-3",
                reasonLabel = "Motivo",
                reason = "Errado sobre a Bíblia",
                commentLabel = "Comentário",
                contentLabel = "O que a IA escreveu",
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN a chat about no reading WHEN loading the texts THEN the place is only the chat`() = runTest {
        // Given
        prepareScenario(languageTag = "en-US")
        val state = state(
            source = AiContentSource.CHAT,
            reference = null,
        )

        // When
        val texts = loadTexts(state)

        // Then
        assertEquals("Assistant", texts.place)
    }

    @Test
    fun `GIVEN the study of a chapter WHEN loading the texts THEN the place names it`() = runTest {
        // Given
        prepareScenario(languageTag = "en-US")
        val state = state(source = AiContentSource.CHAPTER_STUDY)

        // When
        val texts = loadTexts(state)

        // Then
        assertEquals("AI study, Genesis 1-3", texts.place)
    }

    @Test
    fun `GIVEN no reason WHEN loading the texts THEN names none`() = runTest {
        // Given
        prepareScenario(languageTag = "en-US")
        val state = state(selectedReason = null)

        // When
        val texts = loadTexts(state)

        // Then
        assertEquals(null, texts.reason)
    }

    @Test
    fun `GIVEN each reason WHEN loading the texts THEN names it as its own`() = runTest {
        // Given
        prepareScenario(languageTag = "en-US")
        val states = AiContentReportReason.entries.map { reason -> state(selectedReason = reason) }

        // When
        val reasons = states.associate { state -> state.selectedReason to loadTexts(state).reason }

        // Then
        assertEquals(
            expected = mapOf<AiContentReportReason?, String?>(
                AiContentReportReason.OFFENSIVE to "Offensive or inappropriate",
                AiContentReportReason.WRONG to "Wrong about the Bible",
                AiContentReportReason.OTHER to "Another reason",
            ),
            actual = reasons,
        )
    }

    private fun state(
        source: AiContentSource = AiContentSource.DAY_STUDY,
        reference: String? = "Genesis 1-3",
        selectedReason: AiContentReportReason? = AiContentReportReason.WRONG,
    ): ReportAiContentUiState = ReportAiContentUiState(
        source = source,
        reference = reference,
        content = "The AI text",
        selectedReason = selectedReason,
        comment = "A comment",
        isSending = false,
        failure = null,
    )

    private fun prepareScenario(languageTag: String) {
        Locale.setDefault(Locale.forLanguageTag(languageTag))
        loadTexts = LoadReportEmailTextsImpl()
    }
}
