package com.quare.bibleplanner.windows.bridge.screen.app

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveAppStateTest {
    @Test
    fun `GIVEN a theme and a language WHEN observing THEN the state has the book names of that language`() = runTest {
        // Given
        val observeAppState = createObserveAppState(Language.PORTUGUESE_BRAZIL)

        // When
        val state = observeAppState().first().getOrThrow()

        // Then
        assertEquals(
            readContractLines("app-state.json").single(),
            Json.encodeToString(AppState.serializer(), state),
        )
    }

    @Test
    fun `GIVEN a language stored again WHEN observing THEN the state comes only once`() = runTest {
        // Given
        val observeAppState = createObserveAppState(Language.SPANISH, Language.SPANISH, Language.ENGLISH)

        // When
        val locales = observeAppState().toList().map { state -> state.getOrThrow().locale }

        // Then
        assertEquals("en", locales.last())
        assertEquals(locales.distinct(), locales)
    }

    @Test
    fun `GIVEN a language that fails to read WHEN observing THEN the error comes as the last value`() = runTest {
        // Given
        val observeAppState = ObserveAppState(
            themes = flowOf(Theme.DARK),
            languages = flow { throw IllegalStateException("boom") },
            getBookNames = { emptyMap() },
            getBookGroupTitles = { emptyMap() },
            getTestamentTitles = { emptyMap() },
        )

        // When
        val states = observeAppState().toList()

        // Then
        assertEquals(listOf<String?>("boom"), states.map { state -> state.exceptionOrNull()?.message })
    }

    private fun createObserveAppState(vararg languages: Language): ObserveAppState = ObserveAppState(
        themes = flowOf(Theme.DARK),
        languages = flowOf(*languages),
        getBookNames = { language -> mapOf(BookId.GEN to "GEN in $language") },
        getBookGroupTitles = { language -> mapOf(BookGroup.Pentateuch to "Pentateuch in $language") },
        getTestamentTitles = { language -> mapOf(BookTestament.OldTestament to "OldTestament in $language") },
    )
}
