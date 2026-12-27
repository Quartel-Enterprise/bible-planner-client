package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.NavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.accountdetails.presentation.viewmodel.AccountDetailsViewModel
import com.quare.bibleplanner.feature.accountdetails.presentation.viewmodel.RenameDeviceViewModel
import com.quare.bibleplanner.feature.deleteaccount.presentation.viewmodel.DeleteAccountViewModel
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.CropPhotoViewModel
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.EditNameViewModel
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.EditProfileViewModel
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.ProfilePhotoViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.account.AccountDetailsAction
import com.quare.bibleplanner.windows.bridge.screen.account.AccountDetailsEvent
import com.quare.bibleplanner.windows.bridge.screen.account.AccountDetailsState
import com.quare.bibleplanner.windows.bridge.screen.account.AccountMapper
import com.quare.bibleplanner.windows.bridge.screen.account.DeleteAccountAction
import com.quare.bibleplanner.windows.bridge.screen.account.DeleteAccountEvent
import com.quare.bibleplanner.windows.bridge.screen.account.DeleteAccountState
import com.quare.bibleplanner.windows.bridge.screen.account.RenameDeviceEvent
import com.quare.bibleplanner.windows.bridge.screen.account.RenameDeviceState
import com.quare.bibleplanner.windows.bridge.screen.dialog.ErrorAction
import com.quare.bibleplanner.windows.bridge.screen.editprofile.CropPhotoEvent
import com.quare.bibleplanner.windows.bridge.screen.editprofile.CropPhotoState
import com.quare.bibleplanner.windows.bridge.screen.editprofile.EditNameAction
import com.quare.bibleplanner.windows.bridge.screen.editprofile.EditNameEvent
import com.quare.bibleplanner.windows.bridge.screen.editprofile.EditNameState
import com.quare.bibleplanner.windows.bridge.screen.editprofile.EditProfileEvent
import com.quare.bibleplanner.windows.bridge.screen.editprofile.EditProfileMapper
import com.quare.bibleplanner.windows.bridge.screen.editprofile.PhotoAction
import com.quare.bibleplanner.windows.bridge.screen.editprofile.PhotoSourceEvent
import com.quare.bibleplanner.windows.bridge.screen.editprofile.PhotoSourceState
import com.quare.bibleplanner.windows.bridge.screen.editprofile.follow
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val accountMapper = AccountMapper()
private val editMapper = EditProfileMapper()

internal fun createAccountDetailsScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(AccountDetailsViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(AccountDetailsState.serializer(), accountMapper.mapDetails(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(
                    json.encodeToJsonElement(AccountDetailsAction.serializer(), accountMapper.mapDetailsAction(action)),
                )
            }
        },
        handleEvent = { event ->
            accountMapper
                .mapDetailsEventOrNull(
                    event = json.decodeFromJsonElement(AccountDetailsEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createRenameDeviceScreen(
    koin: Koin,
    json: Json,
    route: RenameDeviceNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(RenameDeviceViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(viewModel.currentName),
            scope = viewModel.viewModelScope,
        ),
        encodeState = { name ->
            json.encodeToJsonElement(RenameDeviceState.serializer(), accountMapper.mapRename(name))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(ErrorAction.serializer(), accountMapper.mapRenameAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(
                accountMapper.mapRenameEvent(json.decodeFromJsonElement(RenameDeviceEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createDeleteAccountScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(DeleteAccountViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(DeleteAccountState.serializer(), accountMapper.mapDeletion(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(
                    json.encodeToJsonElement(DeleteAccountAction.serializer(), accountMapper.mapDeletionAction(action)),
                )
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(
                accountMapper.mapDeletionEvent(json.decodeFromJsonElement(DeleteAccountEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

// Why: the ViewModel leaves the navigation to its UI, as the next one gives way to what it opens.
internal fun createEditProfileScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(EditProfileViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    val navigator = koin.get<Navigator>()
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(Unit),
            scope = viewModel.viewModelScope,
        ),
        encodeState = { JsonObject(emptyMap()) },
        watchActions = {
            viewModel.actionWatcher.observe { action -> navigator.navigateReplacingTop(action.route) }
        },
        handleEvent = { event ->
            viewModel.onEvent(editMapper.mapEvent(json.decodeFromJsonElement(EditProfileEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

internal fun createEditNameScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(EditNameViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(EditNameState.serializer(), editMapper.mapName(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(EditNameAction.serializer(), editMapper.mapNameAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(editMapper.mapNameEvent(json.decodeFromJsonElement(EditNameEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

// Why: route is the choice of a photo or the photo enlarged, which offers the same.
internal fun createPhotoSourceScreen(
    koin: Koin,
    json: Json,
    route: NavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(ProfilePhotoViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    val navigator = koin.get<Navigator>()
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(PhotoSourceState.serializer(), editMapper.mapPhoto(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                navigator.follow(
                    action = action,
                    current = route,
                )
                editMapper.mapPhotoActionOrNull(action)?.let { shown ->
                    onAction(json.encodeToJsonElement(PhotoAction.serializer(), shown))
                }
            }
        },
        handleEvent = { event ->
            val photoEvent = json.decodeFromJsonElement(PhotoSourceEvent.serializer(), event)
            editMapper.mapPhotoEventOrNull(photoEvent)?.let(viewModel::onEvent)
                ?: navigator.navigateBackFrom(route)
        },
        clear = holder::clear,
    )
}

internal fun createCropPhotoScreen(
    koin: Koin,
    json: Json,
    route: CropPhotoNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(CropPhotoViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                CropPhotoState.serializer(),
                editMapper.mapCrop(
                    state = state,
                    path = route.file.path,
                ),
            )
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(PhotoAction.serializer(), editMapper.mapCropAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(editMapper.mapCropEvent(json.decodeFromJsonElement(CropPhotoEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}
