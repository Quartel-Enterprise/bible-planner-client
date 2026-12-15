package com.quare.bibleplanner.feature.chat.presentation

import bibleplanner.feature.chat.generated.strings.BundledStrings
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetDefaultChatSuggestionsUseCaseTest {
    private lateinit var useCase: GetDefaultChatSuggestionsUseCase

    @BeforeTest
    fun setUp() {
        useCase = GetDefaultChatSuggestionsUseCase()
    }

    @Test
    fun `GIVEN a reading WHEN asking for starters THEN offers the questions about the reading`() = runTest {
        // When
        val suggestions = useCase(hasReadingContext = true)

        // Then
        assertEquals(
            expected = listOf(
                BundledStrings.chat_default_suggestion_summary.read(),
                BundledStrings.chat_default_suggestion_context.read(),
                BundledStrings.chat_default_suggestion_application.read(),
            ),
            actual = suggestions,
        )
    }

    @Test
    fun `GIVEN no reading WHEN asking for starters THEN offers the open questions`() = runTest {
        // When
        val suggestions = useCase(hasReadingContext = false)

        // Then
        assertEquals(
            expected = listOf(
                BundledStrings.chat_default_suggestion_start.read(),
                BundledStrings.chat_default_suggestion_plan.read(),
                BundledStrings.chat_default_suggestion_grace.read(),
            ),
            actual = suggestions,
        )
    }
}
