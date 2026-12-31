package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiEvent
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiState
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiEvent
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiState
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionModel
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiEvent
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiState
import software.quare.loadable.Loadable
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
    private val suggestionEvents = listOf(
        StudySuggestionEvent.SetEnabled(isOn = true),
        StudySuggestionEvent.SetEnabled(isOn = false),
        StudySuggestionEvent.Select(StudySuggestionMode.DIALOG),
        StudySuggestionEvent.Select(StudySuggestionMode.BANNER),
        StudySuggestionEvent.SetSync(isOn = true),
        StudySuggestionEvent.SetSync(isOn = false),
        StudySuggestionEvent.Dismiss,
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
                contrast = ContrastType.Standard,
                isSyncOn = true,
                isCoverAnimationsOn = null,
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
                contrast = ContrastType.Standard,
                isSyncOn = true,
                isCoverAnimationsOn = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN each contrast selected WHEN mapping the theme THEN has that one`() {
        // Given
        val states = ContrastType.entries.map { contrast -> themeState(selectedContrast = contrast) }

        // When
        val contrasts = states.map { state -> mapper.mapTheme(state).contrast }

        // Then
        assertEquals(listOf(ContrastType.Standard, ContrastType.Medium, ContrastType.High), contrasts)
    }

    @Test
    fun `GIVEN the covers off and their animations on and off WHEN mapping the theme THEN tells the three apart`() {
        // Given
        val states = listOf(null, true, false).map { isOn -> themeState(isCoverAnimationsToggleOn = isOn) }

        // When
        val switches = states.map { state -> mapper.mapTheme(state).isCoverAnimationsOn }

        // Then
        assertEquals(listOf(null, true, false), switches)
    }

    @Test
    fun `GIVEN the switch of the cover animations WHEN mapping its event THEN keeps its new value`() {
        // Given
        val events = listOf(true, false).map(ThemeEvent::SetCoverAnimations)

        // When
        val mapped = events.map { event ->
            mapper.mapThemeEventOrNull(
                event = event,
                state = themeState(isCoverAnimationsToggleOn = false),
            )
        }

        // Then
        assertEquals(
            listOf<ThemeSelectionUiEvent?>(
                ThemeSelectionUiEvent.CoverAnimationsToggleClicked(isNewValueOn = true),
                ThemeSelectionUiEvent.CoverAnimationsToggleClicked(isNewValueOn = false),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the covers off WHEN mapping the event of their switch THEN ignores it`() {
        // Given
        val state = themeState(isCoverAnimationsToggleOn = null)

        // When
        val mapped = mapper.mapThemeEventOrNull(
            event = ThemeEvent.SetCoverAnimations(isOn = true),
            state = state,
        )

        // Then
        assertNull(mapped)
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
            ThemeEvent.SelectContrast(ContrastType.High),
            ThemeEvent.SetSync(isOn = true),
            ThemeEvent.SetSync(isOn = false),
            ThemeEvent.Dismiss,
        )

        // When
        val mapped = events.map { event ->
            mapper.mapThemeEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<ThemeSelectionUiEvent?>(
                ThemeSelectionUiEvent.OnThemeSelected(Theme.LIGHT),
                ThemeSelectionUiEvent.OnContrastSelected(ContrastType.High),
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
            ThemeEvent.SelectContrast(ContrastType.High),
            ThemeEvent.SetSync(isOn = true),
            ThemeEvent.SetSync(isOn = false),
            ThemeEvent.Dismiss,
        )

        // When
        val mapped = events.map { event ->
            mapper.mapThemeEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf(
                ThemeSelectionUiEvent.OnThemeSelected(Theme.LIGHT),
                ThemeSelectionUiEvent.OnContrastSelected(ContrastType.High),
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

    @Test
    fun `GIVEN a suggestion that loads WHEN mapping it THEN its values are null and the sync is off`() {
        // Given
        val state = suggestionState(
            settings = Loadable.Loading,
            isLoggedIn = false,
            isSyncEnabled = false,
        )

        // When
        val mapped = mapper.mapStudySuggestion(state)

        // Then
        assertEquals(
            StudySuggestionState(
                isEnabled = null,
                mode = null,
                isSyncOn = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the suggestion on as a banner and off as a dialog WHEN mapping it THEN has both values`() {
        // Given
        val states = listOf(
            true to StudySuggestionMode.BANNER,
            false to StudySuggestionMode.DIALOG,
        ).map { (isEnabled, mode) ->
            suggestionState(
                settings = Loadable.Loaded(
                    StudySuggestionSettingsModel(
                        isEnabled = isEnabled,
                        mode = mode,
                    ),
                ),
            )
        }

        // When
        val mapped = states.map(mapper::mapStudySuggestion)

        // Then
        assertEquals(
            listOf(
                StudySuggestionState(
                    isEnabled = true,
                    mode = StudySuggestionMode.BANNER,
                    isSyncOn = true,
                ),
                StudySuggestionState(
                    isEnabled = false,
                    mode = StudySuggestionMode.DIALOG,
                    isSyncOn = true,
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the sync saved on and off WHEN mapping the suggestion THEN it is on only while logged in`() {
        // Given
        val states = syncCases.map { (isLoggedIn, isSyncEnabled) ->
            suggestionState(
                isLoggedIn = isLoggedIn,
                isSyncEnabled = isSyncEnabled,
            )
        }

        // When
        val syncs = states.map { state -> mapper.mapStudySuggestion(state).isSyncOn }

        // Then
        assertEquals(listOf(true, false, false, false), syncs)
    }

    @Test
    fun `GIVEN someone logged in WHEN mapping the suggestion events THEN each becomes its own`() {
        // Given
        val state = suggestionState(isLoggedIn = true)

        // When
        val mapped = suggestionEvents.map { event ->
            mapper.mapStudySuggestionEvent(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf(
                StudySuggestionUiEvent.OnToggleClick(isNewValueOn = true),
                StudySuggestionUiEvent.OnToggleClick(isNewValueOn = false),
                StudySuggestionUiEvent.OnModeClick(StudySuggestionMode.DIALOG),
                StudySuggestionUiEvent.OnModeClick(StudySuggestionMode.BANNER),
                StudySuggestionUiEvent.SyncToggleClicked(isNewValueOn = true),
                StudySuggestionUiEvent.SyncToggleClicked(isNewValueOn = false),
                StudySuggestionUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN nobody logged in WHEN mapping the suggestion events THEN only the sync asks to log in`() {
        // Given
        val state = suggestionState(isLoggedIn = false)

        // When
        val mapped = suggestionEvents.map { event ->
            mapper.mapStudySuggestionEvent(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf(
                StudySuggestionUiEvent.OnToggleClick(isNewValueOn = true),
                StudySuggestionUiEvent.OnToggleClick(isNewValueOn = false),
                StudySuggestionUiEvent.OnModeClick(StudySuggestionMode.DIALOG),
                StudySuggestionUiEvent.OnModeClick(StudySuggestionMode.BANNER),
                StudySuggestionUiEvent.SyncToggleBlockedClicked,
                StudySuggestionUiEvent.SyncToggleBlockedClicked,
                StudySuggestionUiEvent.OnDismiss,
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
        selectedContrast: ContrastType = ContrastType.Standard,
        isLoggedIn: Boolean = true,
        isSyncEnabled: Boolean = true,
        isCoverAnimationsToggleOn: Boolean? = null,
    ): ThemeSelectionUiState = ThemeSelectionUiState(
        isMaterialYouToggleOn = null,
        options = options,
        selectedContrast = selectedContrast,
        isSyncEnabled = isSyncEnabled,
        isLoggedIn = isLoggedIn,
        isCoverAnimationsToggleOn = isCoverAnimationsToggleOn,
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

    private fun suggestionState(
        settings: Loadable<StudySuggestionSettingsModel> = Loadable.Loaded(
            StudySuggestionSettingsModel(
                isEnabled = true,
                mode = StudySuggestionMode.DIALOG,
            ),
        ),
        isLoggedIn: Boolean = true,
        isSyncEnabled: Boolean = true,
    ): StudySuggestionUiState = StudySuggestionUiState(
        settings = settings,
        isSyncEnabled = isSyncEnabled,
        isLoggedIn = isLoggedIn,
    )
}
