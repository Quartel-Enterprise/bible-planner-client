package com.quare.bibleplanner.feature.profile.domain.usecase

import com.quare.bibleplanner.core.preferences.materialyou.domain.usecase.GetIsDynamicColorsEnabledFlow
import com.quare.bibleplanner.core.preferences.materialyou.domain.usecase.IsDynamicColorSupported
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetContrastTypeFlow
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeOptionFlow

// Why: grouped, so the factory that reads them stays within the parameters Koin's factoryOf takes.
internal data class ProfileThemeUseCases(
    val getThemeOptionFlow: GetThemeOptionFlow,
    val getContrastTypeFlow: GetContrastTypeFlow,
    val getIsDynamicColorsEnabledFlow: GetIsDynamicColorsEnabledFlow,
    val isDynamicColorSupported: IsDynamicColorSupported,
)
