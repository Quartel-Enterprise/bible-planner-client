package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.chat.presentation.viewmodel.ChatViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.chat.ChatAction
import com.quare.bibleplanner.windows.bridge.screen.chat.ChatEvent
import com.quare.bibleplanner.windows.bridge.screen.chat.ChatMapper
import com.quare.bibleplanner.windows.bridge.screen.chat.ChatState
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

internal fun createChatScreen(
    koin: Koin,
    json: Json,
    route: ChatNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(ChatViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    val navigator = koin.get<Navigator>()
    val mapper = ChatMapper()
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = ChatState.serializer(),
                value = mapper.mapState(state),
            )
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(
                    json.encodeToJsonElement(
                        serializer = ChatAction.serializer(),
                        value = mapper.mapAction(action),
                    ),
                )
            }
        },
        handleEvent = { payload ->
            val event = json.decodeFromJsonElement(
                deserializer = ChatEvent.serializer(),
                element = payload,
            )
            if (event == ChatEvent.Back) navigator.navigateBackFrom(route)
            mapper
                .mapEvent(
                    event = event,
                    state = viewModel.uiState.value,
                ).forEach(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
