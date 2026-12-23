package com.quare.bibleplanner.feature.readingreminder.presentation.model

sealed interface ReadingReminderUiAction {
    data object OpenNotificationSettings : ReadingReminderUiAction
}
