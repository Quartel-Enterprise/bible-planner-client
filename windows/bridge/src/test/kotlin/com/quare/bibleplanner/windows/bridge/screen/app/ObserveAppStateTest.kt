package com.quare.bibleplanner.windows.bridge.screen.app

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveAppStateTest {
    @Test
    fun `GIVEN a theme a contrast and a language WHEN observing THEN the state has each and the book names`() =
        runTest {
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
            contrasts = flowOf(ContrastType.High),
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

    @Test
    fun `GIVEN a contrast that fails to read WHEN observing THEN the error comes as the last value`() = runTest {
        // Given
        val observeAppState = createObserveAppState(
            Language.ENGLISH,
            contrasts = flow { throw IllegalStateException("boom") },
        )

        // When
        val states = observeAppState().toList()

        // Then
        assertEquals(listOf<String?>("boom"), states.map { state -> state.exceptionOrNull()?.message })
    }

    @Test
    fun `GIVEN the app told of its state WHEN only the contrast changes THEN tells it again with the new one`() =
        runTest {
            // Given
            val contrasts = MutableSharedFlow<ContrastType>(replay = 1)
            contrasts.emit(ContrastType.Standard)
            val observeAppState = createObserveAppState(
                Language.ENGLISH,
                contrasts = contrasts,
            )
            val states = mutableListOf<AppState>()
            backgroundScope.launch { observeAppState().collect { state -> states += state.getOrThrow() } }
            runCurrent()

            // When
            contrasts.emit(ContrastType.High)
            runCurrent()

            // Then
            assertEquals(listOf(ContrastType.Standard, ContrastType.High), states.map(AppState::contrast))
            assertEquals(states.first().copy(contrast = ContrastType.High), states.last())
        }

    @Test
    fun `GIVEN the app told of its state WHEN the same contrast is stored again THEN is not told twice`() = runTest {
        // Given
        val contrasts = MutableSharedFlow<ContrastType>(replay = 1)
        contrasts.emit(ContrastType.Medium)
        val observeAppState = createObserveAppState(
            Language.ENGLISH,
            contrasts = contrasts,
        )
        val states = mutableListOf<AppState>()
        backgroundScope.launch { observeAppState().collect { state -> states += state.getOrThrow() } }
        runCurrent()

        // When
        contrasts.emit(ContrastType.Medium)
        runCurrent()

        // Then
        assertEquals(listOf(ContrastType.Medium), states.map(AppState::contrast))
    }

    private fun createObserveAppState(
        vararg languages: Language,
        contrasts: Flow<ContrastType> = flowOf(ContrastType.High),
    ): ObserveAppState = ObserveAppState(
        themes = flowOf(Theme.DARK),
        contrasts = contrasts,
        languages = flowOf(*languages),
        getBookNames = { language -> mapOf(BookId.GEN to "GEN in $language") },
        getBookGroupTitles = { language -> mapOf(BookGroup.Pentateuch to "Pentateuch in $language") },
        getTestamentTitles = { language -> mapOf(BookTestament.OldTestament to "OldTestament in $language") },
    )
}
