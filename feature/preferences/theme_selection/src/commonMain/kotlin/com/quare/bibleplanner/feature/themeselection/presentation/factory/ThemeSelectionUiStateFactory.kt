package com.quare.bibleplanner.feature.themeselection.presentation.factory

import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.preferences.materialyou.domain.usecase.GetIsDynamicColorsEnabledFlow
import com.quare.bibleplanner.core.preferences.materialyou.domain.usecase.IsDynamicColorSupported
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetContrastTypeFlow
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeOptionFlow
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeSyncEnabledFlow
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.feature.themeselection.presentation.model.ThemeSelectionUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart

internal class ThemeSelectionUiStateFactory(
    private val getThemeOptionFlow: GetThemeOptionFlow,
    private val getIsDynamicColorsEnabledFlow: GetIsDynamicColorsEnabledFlow,
    private val getContrastTypeFlow: GetContrastTypeFlow,
    private val isDynamicColorSupported: IsDynamicColorSupported,
    private val getThemeSyncEnabledFlow: GetThemeSyncEnabledFlow,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val observeCoversEnabled: ObserveCoversEnabled,
    private val observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
) {
    fun create(): Flow<ThemeSelectionUiState> = combine(
        observePreferences(),
        observeCoverAnimationsToggle(),
    ) { state, isCoverAnimationsToggleOn -> state.copy(isCoverAnimationsToggleOn = isCoverAnimationsToggleOn) }

    // Why: the flag may wait seconds for the first fetch of the remote config, and the rest of the sheet must not.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeCoverAnimationsToggle(): Flow<Boolean?> = observeCoversEnabled()
        .flatMapLatest { areCoversEnabled ->
            if (areCoversEnabled) observeCoverAnimationsEnabled() else flowOf(null)
        }.onStart { emit(null) }
        .distinctUntilChanged()

    private fun observePreferences(): Flow<ThemeSelectionUiState> = combine(
        getThemeOptionFlow(),
        getIsDynamicColorsEnabledFlow(),
        getContrastTypeFlow(),
        getThemeSyncEnabledFlow(),
        observeAuthenticatedUserId(),
    ) { theme, isDynamicColorEnabled, contrast, isSyncEnabled, userId ->
        ThemeSelectionUiState(
            isMaterialYouToggleOn = isDynamicColorEnabled.takeIf { isDynamicColorSupported() },
            options = ThemeOptionsFactory.themeOptions.map { themeOption ->
                themeOption.copy(isActive = themeOption.preference == theme)
            },
            selectedContrast = contrast,
            isSyncEnabled = isSyncEnabled,
            isLoggedIn = userId != null,
            isCoverAnimationsToggleOn = null,
        )
    }
}
