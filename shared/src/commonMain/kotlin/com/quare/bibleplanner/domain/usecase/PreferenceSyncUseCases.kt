package com.quare.bibleplanner.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.ObserveSelectedVersionSync
import com.quare.bibleplanner.core.preferences.materialyou.domain.usecase.ObserveDynamicColorsSync
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.usecase.ObserveStudySuggestionSync
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.ObserveThemeSync
import com.quare.bibleplanner.feature.applanguage.domain.usecase.ObserveLanguageSync

// Why: grouped, so the use case that starts them stays within the parameters Koin's factoryOf takes.
internal data class PreferenceSyncUseCases(
    val observeThemeSync: ObserveThemeSync,
    val observeDynamicColorsSync: ObserveDynamicColorsSync,
    val observeLanguageSync: ObserveLanguageSync,
    val observeStudySuggestionSync: ObserveStudySuggestionSync,
    val observeSelectedVersionSync: ObserveSelectedVersionSync,
)
