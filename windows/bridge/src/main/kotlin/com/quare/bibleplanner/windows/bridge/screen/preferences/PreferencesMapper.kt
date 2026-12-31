package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiEvent
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiState
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiEvent
import com.quare.bibleplanner.feature.studysuggestion.presentation.model.StudySuggestionUiState
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiEvent
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiState
import software.quare.loadable.valueOrNull

// Why: logged out, turning the sync on asks to log in first instead, as on the other UIs.
internal class PreferencesMapper {
    fun mapTheme(state: ThemeSelectionUiState): ThemeState = ThemeState(
        theme = state.options.find { option -> option.isActive }?.preference,
        themes = state.options.map { option -> option.preference },
        contrast = state.selectedContrast,
        isSyncOn = state.isLoggedIn && state.isSyncEnabled,
        isCoverAnimationsOn = state.isCoverAnimationsToggleOn,
    )

    // Why: null for the switch of the covers when the covers went off meanwhile, which hides it.
    fun mapThemeEventOrNull(
        event: ThemeEvent,
        state: ThemeSelectionUiState,
    ): ThemeSelectionUiEvent? = when (event) {
        is ThemeEvent.Select -> ThemeSelectionUiEvent.OnThemeSelected(event.theme)

        is ThemeEvent.SelectContrast -> ThemeSelectionUiEvent.OnContrastSelected(event.contrast)

        is ThemeEvent.SetCoverAnimations ->
            ThemeSelectionUiEvent
                .CoverAnimationsToggleClicked(event.isOn)
                .takeIf { state.isCoverAnimationsToggleOn != null }

        is ThemeEvent.SetSync -> if (state.isLoggedIn) {
            ThemeSelectionUiEvent.SyncToggleClicked(event.isOn)
        } else {
            ThemeSelectionUiEvent.SyncToggleBlockedClicked
        }

        ThemeEvent.Dismiss -> ThemeSelectionUiEvent.OnDismiss
    }

    fun mapLanguage(state: AppLanguageUiState): LanguageState = LanguageState(
        locale = state.selectedLanguage.toLocaleTag(),
        locales = state.languages.map { language -> language.toLocaleTag() },
        isSyncOn = state.isLoggedIn && state.isSyncEnabled,
    )

    // Why: null for a language the app doesn't have.
    fun mapLanguageEventOrNull(
        event: LanguageEvent,
        state: AppLanguageUiState,
    ): AppLanguageUiEvent? = when (event) {
        is LanguageEvent.Select -> event.locale.toLanguageOrNull()?.let(AppLanguageUiEvent::OnLanguageSelected)

        is LanguageEvent.SetSync -> if (state.isLoggedIn) {
            AppLanguageUiEvent.SyncToggleClicked(event.isOn)
        } else {
            AppLanguageUiEvent.SyncToggleBlockedClicked
        }

        LanguageEvent.Dismiss -> AppLanguageUiEvent.OnDismiss
    }

    fun mapStudySuggestion(state: StudySuggestionUiState): StudySuggestionState {
        val settings = state.settings.valueOrNull()
        return StudySuggestionState(
            isEnabled = settings?.isEnabled,
            mode = settings?.mode,
            isSyncOn = state.isLoggedIn && state.isSyncEnabled,
        )
    }

    fun mapStudySuggestionEvent(
        event: StudySuggestionEvent,
        state: StudySuggestionUiState,
    ): StudySuggestionUiEvent = when (event) {
        is StudySuggestionEvent.SetEnabled -> StudySuggestionUiEvent.OnToggleClick(event.isOn)

        is StudySuggestionEvent.Select -> StudySuggestionUiEvent.OnModeClick(event.mode)

        is StudySuggestionEvent.SetSync -> if (state.isLoggedIn) {
            StudySuggestionUiEvent.SyncToggleClicked(event.isOn)
        } else {
            StudySuggestionUiEvent.SyncToggleBlockedClicked
        }

        StudySuggestionEvent.Dismiss -> StudySuggestionUiEvent.OnDismiss
    }
}
