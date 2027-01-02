package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ResumeInterruptedBibleVersionDownloads
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.downloads.DownloadsAction
import com.quare.bibleplanner.windows.bridge.screen.downloads.DownloadsEvent
import com.quare.bibleplanner.windows.bridge.screen.downloads.DownloadsState
import com.quare.bibleplanner.windows.bridge.screen.downloads.HandleDownloadsEvent
import com.quare.bibleplanner.windows.bridge.screen.downloads.WindowsDownloads
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.koin.core.Koin

// Why: open while the app is, since a download goes on whatever page is in view.
internal fun createDownloadsScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val scope = MainScope()
    val downloads = koin.get<WindowsDownloads>()
    val actionWatcher = FlowWatcher(
        flow = downloads.actions,
        scope = scope,
    )
    // Why: here and not as the process starts, which a reminder's button does too, with nobody to tell how it ended.
    scope.launch { koin.get<ResumeInterruptedBibleVersionDownloads>()() }
    val handleDownloadsEvent = HandleDownloadsEvent(
        navigator = koin.get(),
        trackEvent = koin.get(),
    )
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = downloads.state,
            scope = scope,
        ),
        encodeState = { state -> json.encodeToJsonElement(DownloadsState.serializer(), state) },
        watchActions = { onAction ->
            actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(DownloadsAction.serializer(), action))
            }
        },
        handleEvent = { event ->
            handleDownloadsEvent(json.decodeFromJsonElement(DownloadsEvent.serializer(), event))
        },
        clear = scope::cancel,
    )
}
