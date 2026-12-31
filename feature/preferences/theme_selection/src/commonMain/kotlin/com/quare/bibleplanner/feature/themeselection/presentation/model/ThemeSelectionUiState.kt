package com.quare.bibleplanner.feature.themeselection.presentation.model

import com.quare.bibleplanner.core.model.theme.ContrastType

data class ThemeSelectionUiState(
    val isMaterialYouToggleOn: Boolean?,
    val options: List<ThemeSelectionModel>,
    val selectedContrast: ContrastType,
    val isSyncEnabled: Boolean,
    val isLoggedIn: Boolean,
    // Why: null while the covers are off, and then the sheet has no switch for them.
    val isCoverAnimationsToggleOn: Boolean?,
)
