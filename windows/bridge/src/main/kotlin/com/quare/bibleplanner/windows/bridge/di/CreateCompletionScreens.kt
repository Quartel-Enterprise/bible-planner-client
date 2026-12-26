package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.viewmodel.DayReadingCompleteBannerViewModel
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.viewmodel.DayReadingCompleteViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.completion.CompletionAction
import com.quare.bibleplanner.windows.bridge.screen.completion.CompletionEvent
import com.quare.bibleplanner.windows.bridge.screen.completion.CompletionMapper
import com.quare.bibleplanner.windows.bridge.screen.completion.CompletionState
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = CompletionMapper()

internal fun createCompletionScreen(
    koin: Koin,
    json: Json,
    route: DayReadingCompleteNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(DayReadingCompleteViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = CompletionState.serializer(),
                value = mapper.mapState(state),
            )
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(
                    json.encodeToJsonElement(
                        serializer = CompletionAction.serializer(),
                        value = mapper.mapDialogAction(action),
                    ),
                )
            }
        },
        handleEvent = { payload ->
            viewModel.onEvent(
                mapper.mapDialogEvent(
                    event = json.decodeFromJsonElement(
                        deserializer = CompletionEvent.serializer(),
                        element = payload,
                    ),
                    state = viewModel.uiState.value,
                ),
            )
        },
        clear = holder::clear,
    )
}

internal fun createCompletionBannerScreen(
    koin: Koin,
    json: Json,
    day: PlanDayLocationModel,
): BridgeScreen {
    val holder = ViewModelHolder(DayReadingCompleteBannerViewModel::class) { koin.get { parametersOf(day) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = CompletionState.serializer(),
                value = mapper.mapState(state),
            )
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(
                    json.encodeToJsonElement(
                        serializer = CompletionAction.serializer(),
                        value = mapper.mapBannerAction(action),
                    ),
                )
            }
        },
        handleEvent = { payload ->
            mapper
                .mapBannerEventOrNull(
                    event = json.decodeFromJsonElement(
                        deserializer = CompletionEvent.serializer(),
                        element = payload,
                    ),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
