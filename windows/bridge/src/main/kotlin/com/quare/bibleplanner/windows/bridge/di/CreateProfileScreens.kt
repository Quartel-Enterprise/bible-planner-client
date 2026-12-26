package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.applanguage.presentation.AppLanguageViewModel
import com.quare.bibleplanner.feature.profile.presentation.viewmodel.ProfileViewModel
import com.quare.bibleplanner.feature.themeselection.presentation.ThemeSelectionViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.preferences.LanguageEvent
import com.quare.bibleplanner.windows.bridge.screen.preferences.LanguageState
import com.quare.bibleplanner.windows.bridge.screen.preferences.PreferencesMapper
import com.quare.bibleplanner.windows.bridge.screen.preferences.ThemeEvent
import com.quare.bibleplanner.windows.bridge.screen.preferences.ThemeState
import com.quare.bibleplanner.windows.bridge.screen.profile.ProfileAction
import com.quare.bibleplanner.windows.bridge.screen.profile.ProfileEvent
import com.quare.bibleplanner.windows.bridge.screen.profile.ProfileMapper
import com.quare.bibleplanner.windows.bridge.screen.profile.ProfileState
import kotlinx.serialization.json.Json
import org.koin.core.Koin

private val profileMapper = ProfileMapper()
private val preferencesMapper = PreferencesMapper()

internal fun createProfileScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ProfileViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(ProfileState.serializer(), profileMapper.mapState(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                profileMapper.mapActionOrNull(action)?.let { shown ->
                    onAction(json.encodeToJsonElement(ProfileAction.serializer(), shown))
                }
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(profileMapper.mapEvent(json.decodeFromJsonElement(ProfileEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

internal fun createThemeScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(ThemeSelectionViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(ThemeState.serializer(), preferencesMapper.mapTheme(state)) },
        watchActions = {},
        handleEvent = { event ->
            viewModel.onEvent(
                preferencesMapper.mapThemeEvent(
                    event = json.decodeFromJsonElement(ThemeEvent.serializer(), event),
                    state = viewModel.uiState.value,
                ),
            )
        },
        clear = holder::clear,
    )
}

// Why: the app hears of a new language through the app screen, so the action that asks to apply it is left out.
internal fun createLanguageScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(AppLanguageViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(LanguageState.serializer(), preferencesMapper.mapLanguage(state))
        },
        watchActions = {},
        handleEvent = { event ->
            preferencesMapper
                .mapLanguageEventOrNull(
                    event = json.decodeFromJsonElement(LanguageEvent.serializer(), event),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
