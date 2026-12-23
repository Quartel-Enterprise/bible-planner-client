package com.quare.bibleplanner.feature.readingreminder.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestNotificationPermission
import com.quare.bibleplanner.core.provider.platform.notification.GetNotificationPermissionStatus
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionPromptResult
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderEnabled
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderTime
import com.quare.bibleplanner.feature.readingreminder.presentation.factory.ReadingReminderUiStateFactory
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiAction
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiEvent
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime

class ReadingReminderViewModel internal constructor(
    private val setReadingReminderEnabled: SetReadingReminderEnabled,
    private val setReadingReminderTime: SetReadingReminderTime,
    private val getNotificationPermissionStatus: GetNotificationPermissionStatus,
    private val requestNotificationPermission: RequestNotificationPermission,
    private val navigator: Navigator,
    uiStateFactory: ReadingReminderUiStateFactory,
    trackEvent: TrackEvent,
) : TrackedViewModel<ReadingReminderUiEvent>(trackEvent) {
    private val permissionStatus = MutableStateFlow<NotificationPermissionStatus?>(null)
    private val isTimePickerVisible = MutableStateFlow(false)

    // Why: whoever goes to the system settings from here went to get the reminder, so coming back allowed turns it on.
    private var isWaitingForSettings = false

    /*
     * Why: Android doesn't tell a prompt it no longer shows from one closed without an answer, so only this visit takes
     * it as blocked, and the next one asks again.
     */
    private var isPromptExhausted = false

    // Why: a second tap before the system prompt shows would launch another one, leaving the first never answered.
    private var toggleJob: Job? = null

    val uiState: StateFlow<ReadingReminderUiState> = uiStateFactory
        .create(
            permissionStatus = permissionStatus.filterNotNull(),
            isTimePickerVisible = isTimePickerVisible,
        ).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = uiStateFactory.createInitialState(),
        )

    val uiAction: SharedFlow<ReadingReminderUiAction>
        field = MutableSharedFlow<ReadingReminderUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ReadingReminderUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ReadingReminderUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    init {
        viewModelScope.launch { refreshPermissionStatus() }
    }

    override fun handleEvent(event: ReadingReminderUiEvent) {
        when (event) {
            is ReadingReminderUiEvent.OnToggleClick -> toggle(event.isNewValueOn)
            ReadingReminderUiEvent.OnTimeClick -> isTimePickerVisible.value = true
            is ReadingReminderUiEvent.OnTimeSelected -> selectTime(event)
            ReadingReminderUiEvent.OnTimePickerDismiss -> isTimePickerVisible.value = false
            ReadingReminderUiEvent.OnOpenSettingsClick -> openSettings()
            ReadingReminderUiEvent.OnResume -> resume()
            ReadingReminderUiEvent.OnDismiss -> navigator.navigateBack()
        }
    }

    private fun toggle(isNewValueOn: Boolean) {
        if (toggleJob?.isActive == true) return
        toggleJob = viewModelScope.launch {
            val isEnabled = isNewValueOn && isNotificationAllowed()
            // Why: a refused prompt keeps what was stored, a reminder that may only be waiting for the permission.
            if (isEnabled || !isNewValueOn) setReadingReminderEnabled(isEnabled)
            trackToggle(isEnabled)
        }
    }

    private suspend fun isNotificationAllowed(): Boolean {
        if (refreshPermissionStatus() == NotificationPermissionStatus.CAN_ASK) {
            isPromptExhausted = requestNotificationPermission() == NotificationPermissionPromptResult.PERMANENTLY_DENIED
            refreshPermissionStatus()
        }
        return permissionStatus.value == NotificationPermissionStatus.GRANTED
    }

    private fun selectTime(event: ReadingReminderUiEvent.OnTimeSelected) {
        isTimePickerVisible.value = false
        viewModelScope.launch {
            setReadingReminderTime(
                LocalTime(
                    hour = event.hour,
                    minute = event.minute,
                ),
            )
        }
    }

    private fun openSettings() {
        isWaitingForSettings = true
        viewModelScope.launch { uiAction.emit(ReadingReminderUiAction.OpenNotificationSettings) }
    }

    private fun resume() {
        viewModelScope.launch {
            val status = refreshPermissionStatus()
            if (!isWaitingForSettings) return@launch
            isWaitingForSettings = false
            if (status == NotificationPermissionStatus.GRANTED) {
                setReadingReminderEnabled(true)
                trackToggle(true)
            }
        }
    }

    private suspend fun refreshPermissionStatus(): NotificationPermissionStatus {
        val systemStatus = getNotificationPermissionStatus()
        val status = if (isPromptExhausted && systemStatus == NotificationPermissionStatus.CAN_ASK) {
            NotificationPermissionStatus.BLOCKED
        } else {
            systemStatus
        }
        permissionStatus.value = status
        return status
    }

    private fun trackToggle(isEnabled: Boolean) {
        trackEvent(
            name = AnalyticsEventNames.READING_REMINDER_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
