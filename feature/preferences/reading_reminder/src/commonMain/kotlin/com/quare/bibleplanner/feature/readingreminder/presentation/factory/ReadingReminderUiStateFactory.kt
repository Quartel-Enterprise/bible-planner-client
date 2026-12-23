package com.quare.bibleplanner.feature.readingreminder.presentation.factory

import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveReadingReminderSettings
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderContentModel
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import software.quare.loadable.Loadable
import software.quare.loadable.toLoaded

internal class ReadingReminderUiStateFactory(
    private val observeReadingReminderSettings: ObserveReadingReminderSettings,
) {
    fun createInitialState(): ReadingReminderUiState = ReadingReminderUiState(
        content = Loadable.Loading,
        isTimePickerVisible = false,
    )

    fun create(
        permissionStatus: Flow<NotificationPermissionStatus>,
        isTimePickerVisible: Flow<Boolean>,
    ): Flow<ReadingReminderUiState> = combine(
        observeReadingReminderSettings(),
        permissionStatus,
        isTimePickerVisible,
    ) { settings, status, isPickerVisible ->
        ReadingReminderUiState(
            content = ReadingReminderContentModel(
                isOn = settings.isEnabled && status == NotificationPermissionStatus.GRANTED,
                time = settings.time,
                isBlockedBySystem = status == NotificationPermissionStatus.BLOCKED,
            ).toLoaded(),
            isTimePickerVisible = isPickerVisible,
        )
    }
}
