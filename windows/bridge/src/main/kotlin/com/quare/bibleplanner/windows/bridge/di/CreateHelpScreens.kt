package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.connectwatch.presentation.viewmodel.ConnectWatchViewModel
import com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel.ContactSupportViewModel
import com.quare.bibleplanner.feature.legal.presentation.viewmodel.LegalDocumentViewModel
import com.quare.bibleplanner.feature.mobileapp.presentation.MobileAppQrCode
import com.quare.bibleplanner.feature.mobileapp.presentation.viewmodel.MobileAppViewModel
import com.quare.bibleplanner.feature.releasenotes.domain.utils.PlatformVersionsFilter
import com.quare.bibleplanner.feature.releasenotes.presentation.viewmodel.ReleaseNotesViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.help.HelpMapper
import com.quare.bibleplanner.windows.bridge.screen.help.LinkAction
import com.quare.bibleplanner.windows.bridge.screen.help.MobileAppEvent
import com.quare.bibleplanner.windows.bridge.screen.help.MobileAppState
import com.quare.bibleplanner.windows.bridge.screen.help.SupportAction
import com.quare.bibleplanner.windows.bridge.screen.help.SupportEvent
import com.quare.bibleplanner.windows.bridge.screen.help.SupportState
import com.quare.bibleplanner.windows.bridge.screen.help.WatchAction
import com.quare.bibleplanner.windows.bridge.screen.help.WatchEvent
import com.quare.bibleplanner.windows.bridge.screen.help.WatchState
import com.quare.bibleplanner.windows.bridge.screen.legal.LegalAction
import com.quare.bibleplanner.windows.bridge.screen.legal.LegalEvent
import com.quare.bibleplanner.windows.bridge.screen.legal.LegalMapper
import com.quare.bibleplanner.windows.bridge.screen.legal.LegalState
import com.quare.bibleplanner.windows.bridge.screen.releasenotes.ReleaseNotesEvent
import com.quare.bibleplanner.windows.bridge.screen.releasenotes.ReleaseNotesMapper
import com.quare.bibleplanner.windows.bridge.screen.releasenotes.ReleaseNotesState
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val releaseNotesMapper = ReleaseNotesMapper()
private val legalMapper = LegalMapper()
private val helpMapper = HelpMapper()

internal fun createReleaseNotesScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val isFirstVersion = koin.get<PlatformVersionsFilter>().isFirstVersion()
    val holder = ViewModelHolder(ReleaseNotesViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                ReleaseNotesState.serializer(),
                releaseNotesMapper.mapState(
                    state = state,
                    isFirstVersion = isFirstVersion,
                ),
            )
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(LinkAction.serializer(), releaseNotesMapper.mapAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(
                releaseNotesMapper.mapEvent(json.decodeFromJsonElement(ReleaseNotesEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createLegalScreen(
    koin: Koin,
    json: Json,
    route: LegalDocumentNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(LegalDocumentViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(LegalState.serializer(), legalMapper.mapState(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(LegalAction.serializer(), legalMapper.mapAction(action)))
            }
        },
        handleEvent = { event ->
            legalMapper
                .mapEventOrNull(json.decodeFromJsonElement(LegalEvent.serializer(), event))
                ?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createSupportScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ContactSupportViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(SupportState.serializer(), helpMapper.mapSupport(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                helpMapper.mapSupportActionOrNull(action)?.let { mapped ->
                    onAction(json.encodeToJsonElement(SupportAction.serializer(), mapped))
                }
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(helpMapper.mapSupportEvent(json.decodeFromJsonElement(SupportEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

internal fun createWatchScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ConnectWatchViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(WatchState.serializer(), helpMapper.mapWatch(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(WatchAction.serializer(), helpMapper.mapWatchAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(helpMapper.mapWatchEvent(json.decodeFromJsonElement(WatchEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

// Why: the ViewModel has no state, and the code's image is a file each UI reads by itself.
internal fun createMobileAppScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(MobileAppViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flow<MobileAppState> { emit(helpMapper.mapMobileApp(MobileAppQrCode::loadImageBytes)) },
            scope = viewModel.viewModelScope,
        ),
        encodeState = { state -> json.encodeToJsonElement(MobileAppState.serializer(), state) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(LinkAction.serializer(), helpMapper.mapMobileAppAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(
                helpMapper.mapMobileAppEvent(json.decodeFromJsonElement(MobileAppEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}
