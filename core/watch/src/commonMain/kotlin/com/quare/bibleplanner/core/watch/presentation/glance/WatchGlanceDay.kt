package com.quare.bibleplanner.core.watch.presentation.glance

import kotlinx.datetime.LocalDate

data class WatchGlanceDay(
    val date: LocalDate,
    val uiState: WatchGlanceUiState,
    val planProgress: Double,
)
