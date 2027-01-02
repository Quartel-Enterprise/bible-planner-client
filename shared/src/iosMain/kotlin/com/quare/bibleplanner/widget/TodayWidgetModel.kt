package com.quare.bibleplanner.widget

import com.quare.bibleplanner.core.model.theme.Theme

data class TodayWidgetModel(
    val days: List<TodayWidgetDayModel>,
    val languageTag: String,
    val theme: Theme,
)
