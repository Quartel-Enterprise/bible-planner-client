package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.readingreminder.presentation.viewmodel.ReadingReminderViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.reminder.HandleRemindersEvent
import com.quare.bibleplanner.windows.bridge.screen.reminder.ReadingReminderAction
import com.quare.bibleplanner.windows.bridge.screen.reminder.ReadingReminderEvent
import com.quare.bibleplanner.windows.bridge.screen.reminder.ReadingReminderState
import com.quare.bibleplanner.windows.bridge.screen.reminder.ReminderMapper
import com.quare.bibleplanner.windows.bridge.screen.reminder.RemindersEvent
import com.quare.bibleplanner.windows.bridge.screen.reminder.RemindersState
import com.quare.bibleplanner.windows.bridge.screen.reminder.WindowsReadingNotifications
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import software.quare.loadable.valueOrNull

private val mapper = ReminderMapper()

// Why: open while the app is, since the app is who plans the notifications with Windows and hears their clicks.
internal fun createRemindersScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val scope = MainScope()
    val handleRemindersEvent = HandleRemindersEvent(
        permission = koin.get(),
        openReminderDay = koin.get(),
    )
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = koin.get<WindowsReadingNotifications>().state,
            scope = scope,
        ),
        encodeState = { state -> json.encodeToJsonElement(RemindersState.serializer(), state) },
        watchActions = {},
        handleEvent = { payload ->
            val event = json.decodeFromJsonElement(RemindersEvent.serializer(), payload)
            // Why: undispatched, so the dialog's next event already finds the permission this one tells.
            scope.launch(start = CoroutineStart.UNDISPATCHED) { handleRemindersEvent(event) }
        },
        clear = scope::cancel,
    )
}

internal fun createReadingReminderScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ReadingReminderViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        // Why: the app has nothing to draw before the settings are read.
        stateWatcher = FlowWatcher(
            flow = viewModel.uiState.mapNotNull { state -> state.content.valueOrNull() },
            scope = viewModel.viewModelScope,
        ),
        encodeState = { content ->
            json.encodeToJsonElement(ReadingReminderState.serializer(), mapper.mapReminder(content))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(ReadingReminderAction.serializer(), mapper.mapAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapEvent(json.decodeFromJsonElement(ReadingReminderEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}
