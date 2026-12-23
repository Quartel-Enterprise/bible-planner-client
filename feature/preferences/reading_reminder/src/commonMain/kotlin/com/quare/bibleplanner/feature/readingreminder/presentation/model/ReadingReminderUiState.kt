package com.quare.bibleplanner.feature.readingreminder.presentation.model

import software.quare.loadable.Loadable

data class ReadingReminderUiState(
    val content: Loadable<ReadingReminderContentModel>,
    val isTimePickerVisible: Boolean,
)
