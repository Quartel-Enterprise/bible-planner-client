package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrCode
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrViewModel
import com.quare.bibleplanner.feature.donation.presentation.DonationViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import com.quare.bibleplanner.windows.bridge.screen.donation.DonationAction
import com.quare.bibleplanner.windows.bridge.screen.donation.DonationEvent
import com.quare.bibleplanner.windows.bridge.screen.donation.DonationMapper
import com.quare.bibleplanner.windows.bridge.screen.donation.DonationState
import com.quare.bibleplanner.windows.bridge.screen.donation.PixQrState
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import org.koin.core.Koin

private val mapper = DonationMapper()

internal fun createDonationScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(DonationViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(DonationState.serializer(), mapper.mapState(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(DonationAction.serializer(), mapper.mapAction(action)))
            }
        },
        handleEvent = { event ->
            mapper
                .mapEventOrNull(
                    event = json.decodeFromJsonElement(DonationEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createPixQrScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(PixQrViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flow<PixQrState> { emit(mapper.mapPixQr(PixQrCode::loadImageBytes)) },
            scope = viewModel.viewModelScope,
        ),
        encodeState = { state -> json.encodeToJsonElement(PixQrState.serializer(), state) },
        watchActions = {},
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapPixQrEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}
