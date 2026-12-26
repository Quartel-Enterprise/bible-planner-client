package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiEvent
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiState
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionModel
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiEvent
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class PreferencesMapperTest {
    private val mapper = PreferencesMapper()

    // Why: whether someone is logged in, then whether the sync was saved as on.
    private val syncCases = listOf(
        true to true,
        true to false,
        false to true,
        false to false,
    )

    @Test
    fun `GIVEN options that load WHEN mapping the theme THEN there is none yet`() {
        // Given
        val state = themeState(options = emptyList())

        // When
        val mapped = mapper.mapTheme(state)

        // Then
        assertEquals(
            ThemeState(
                theme = null,
                themes = emptyList(),
                isSyncOn = true,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN loaded options WHEN mapping the theme THEN has the active one and all of them in order`() {
        // Given
        val state = themeState()

        // When
        val mapped = mapper.mapTheme(state)

        // Then
        assertEquals(
            ThemeState(
                theme = Theme.DARK,
                themes = listOf(Theme.LIGHT, Theme.DARK, Theme.SYSTEM),
                isSyncOn = true,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the sync saved on and off WHEN mapping the theme THEN it is on only while logged in`() {
        // Given
        val states = syncCases.map { (isLoggedIn, isSyncEnabled) ->
            themeState(
                isLoggedIn = isLoggedIn,
                isSyncEnabled = isSyncEnabled,
            )
        }

        // When
        val syncs = states.map { state -> mapper.mapTheme(state).isSyncOn }

        // Then
        assertEquals(listOf(true, false, false, false), syncs)
    }

    @Test
    fun `GIVEN someone logged in WHEN mapping the theme events THEN selects and switches the sync and dismisses`() {
        // Given
        val state = themeState(isLoggedIn = true)
        val events = listOf(
            ThemeEvent.Select(Theme.LIGHT),
            ThemeEvent.SetSync(isOn = true),
            ThemeEvent.SetSync(isOn = false),
            ThemeEvent.Dismiss,
        )

        // When
        val mapped = events.map { event ->
            mapper.mapThemeEvent(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<ThemeSelectionUiEvent>(
                ThemeSelectionUiEvent.OnThemeSelected(Theme.LIGHT),
                ThemeSelectionUiEvent.SyncToggleClicked(isNewValueOn = true),
                ThemeSelectionUiEvent.SyncToggleClicked(isNewValueOn = false),
                ThemeSelectionUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN nobody logged in WHEN mapping the theme events THEN only the sync asks to log in`() {
        // Given
        val state = themeState(isLoggedIn = false)
        val events = listOf(
            ThemeEvent.Select(Theme.LIGHT),
            ThemeEvent.SetSync(isOn = true),
            ThemeEvent.SetSync(isOn = false),
            ThemeEvent.Dismiss,
        )

        // When
        val mapped = events.map { event ->
            mapper.mapThemeEvent(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf(
                ThemeSelectionUiEvent.OnThemeSelected(Theme.LIGHT),
                ThemeSelectionUiEvent.SyncToggleBlockedClicked,
                ThemeSelectionUiEvent.SyncToggleBlockedClicked,
                ThemeSelectionUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN languages WHEN mapping them THEN each goes by its tag in order`() {
        // Given
        val state = languageState()

        // When
        val mapped = mapper.mapLanguage(state)

        // Then
        assertEquals(
            LanguageState(
                locale = "pt-BR",
                locales = listOf("en", "pt-BR", "es"),
                isSyncOn = true,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the sync saved on and off WHEN mapping the language THEN it is on only while logged in`() {
        // Given
        val states = syncCases.map { (isLoggedIn, isSyncEnabled) ->
            languageState(
                isLoggedIn = isLoggedIn,
                isSyncEnabled = isSyncEnabled,
            )
        }

        // When
        val syncs = states.map { state -> mapper.mapLanguage(state).isSyncOn }

        // Then
        assertEquals(listOf(true, false, false, false), syncs)
    }

    @Test
    fun `GIVEN the tag of every language WHEN mapping its event THEN selects that language`() {
        // Given
        val events = listOf("en", "pt-BR", "es").map { locale -> LanguageEvent.Select(locale) }

        // When
        val mapped = events.map { event ->
            mapper.mapLanguageEventOrNull(
                event = event,
                state = languageState(),
            )
        }

        // Then
        assertEquals(
            listOf<AppLanguageUiEvent?>(
                AppLanguageUiEvent.OnLanguageSelected(Language.ENGLISH),
                AppLanguageUiEvent.OnLanguageSelected(Language.PORTUGUESE_BRAZIL),
                AppLanguageUiEvent.OnLanguageSelected(Language.SPANISH),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN an unknown tag WHEN mapping its event THEN there is no event`() {
        // Given
        val event = LanguageEvent.Select("fr")

        // When
        val mapped = mapper.mapLanguageEventOrNull(
            event = event,
            state = languageState(),
        )

        // Then
        assertNull(mapped)
    }

    @Test
    fun `GIVEN someone logged in WHEN mapping the language events THEN switches the sync and dismisses`() {
        // Given
        val state = languageState(isLoggedIn = true)
        val events = listOf(
            LanguageEvent.SetSync(isOn = true),
            LanguageEvent.SetSync(isOn = false),
            LanguageEvent.Dismiss,
        )

        // When
        val mapped = events.map { event ->
            mapper.mapLanguageEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<AppLanguageUiEvent?>(
                AppLanguageUiEvent.SyncToggleClicked(isNewValueOn = true),
                AppLanguageUiEvent.SyncToggleClicked(isNewValueOn = false),
                AppLanguageUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN nobody logged in WHEN mapping the language events THEN only the sync asks to log in`() {
        // Given
        val state = languageState(isLoggedIn = false)
        val events = listOf(
            LanguageEvent.Select("es"),
            LanguageEvent.SetSync(isOn = true),
            LanguageEvent.SetSync(isOn = false),
            LanguageEvent.Dismiss,
        )

        // When
        val mapped = events.map { event ->
            mapper.mapLanguageEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf(
                AppLanguageUiEvent.OnLanguageSelected(Language.SPANISH),
                AppLanguageUiEvent.SyncToggleBlockedClicked,
                AppLanguageUiEvent.SyncToggleBlockedClicked,
                AppLanguageUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    private fun themeState(
        options: List<ThemeSelectionModel> = Theme.entries.map { theme ->
            ThemeSelectionModel(
                preference = theme,
                isActive = theme == Theme.DARK,
            )
        },
        isLoggedIn: Boolean = true,
        isSyncEnabled: Boolean = true,
    ): ThemeSelectionUiState = ThemeSelectionUiState(
        isMaterialYouToggleOn = null,
        options = options,
        selectedContrast = ContrastType.Standard,
        isSyncEnabled = isSyncEnabled,
        isLoggedIn = isLoggedIn,
    )

    private fun languageState(
        isLoggedIn: Boolean = true,
        isSyncEnabled: Boolean = true,
    ): AppLanguageUiState = AppLanguageUiState(
        selectedLanguage = Language.PORTUGUESE_BRAZIL,
        languages = Language.entries,
        isSyncEnabled = isSyncEnabled,
        isLoggedIn = isLoggedIn,
    )
}
