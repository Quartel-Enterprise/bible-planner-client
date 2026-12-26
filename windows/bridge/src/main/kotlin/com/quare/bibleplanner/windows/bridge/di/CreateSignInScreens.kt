package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.login.presentation.LoginViewModel
import com.quare.bibleplanner.feature.loginsyncnudge.presentation.viewmodel.LoginSyncNudgeViewModel
import com.quare.bibleplanner.feature.loginwarning.presentation.viewmodel.LoginWarningViewModel
import com.quare.bibleplanner.feature.logout.presentation.viewmodel.LogoutViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import com.quare.bibleplanner.windows.bridge.screen.signin.LoginAction
import com.quare.bibleplanner.windows.bridge.screen.signin.LoginEvent
import com.quare.bibleplanner.windows.bridge.screen.signin.LoginNudgeEvent
import com.quare.bibleplanner.windows.bridge.screen.signin.LoginNudgeState
import com.quare.bibleplanner.windows.bridge.screen.signin.LoginState
import com.quare.bibleplanner.windows.bridge.screen.signin.LoginWarningState
import com.quare.bibleplanner.windows.bridge.screen.signin.LogoutAction
import com.quare.bibleplanner.windows.bridge.screen.signin.LogoutEvent
import com.quare.bibleplanner.windows.bridge.screen.signin.LogoutState
import com.quare.bibleplanner.windows.bridge.screen.signin.SignInMapper
import com.quare.bibleplanner.windows.bridge.screen.signin.SignInPages
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = SignInMapper()

/*
 * Why: the sign-in runs in the browser and its session closes the entry, so the native sign-in's actions never come. The
 * client is the app's only one, and the last login opened is the one on screen.
 */
@OptIn(SupabaseExperimental::class)
internal fun createLoginScreen(
    koin: Koin,
    json: Json,
    route: LoginNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(LoginViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    val signInPages = SignInPages()
    koin
        .get<SupabaseClient>()
        .auth.config.urlLauncher = signInPages
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(LoginState.serializer(), mapper.mapLogin(state)) },
        watchActions = { onAction ->
            FlowWatcher(
                flow = signInPages.pages,
                scope = viewModel.viewModelScope,
            ).observe { page -> onAction(json.encodeToJsonElement(LoginAction.serializer(), page)) }
        },
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapLoginEvent(json.decodeFromJsonElement(LoginEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

internal fun createLoginWarningScreen(
    koin: Koin,
    json: Json,
    route: LoginWarningNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(LoginWarningViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = flowOf(viewModel.reason),
            scope = viewModel.viewModelScope,
        ),
        encodeState = { reason ->
            json.encodeToJsonElement(LoginWarningState.serializer(), mapper.mapWarning(reason))
        },
        watchActions = {},
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapWarningEvent(json.decodeFromJsonElement(ConfirmationEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

internal fun createLoginNudgeScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(LoginSyncNudgeViewModel::class) { koin.get() }
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.dontShowAgainWatcher,
        encodeState = { isOn -> json.encodeToJsonElement(LoginNudgeState.serializer(), mapper.mapNudge(isOn)) },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapNudgeEvent(json.decodeFromJsonElement(LoginNudgeEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createLogoutScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(LogoutViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(LogoutState.serializer(), mapper.mapLogout(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(LogoutAction.serializer(), mapper.mapLogoutAction(action)))
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapLogoutEvent(json.decodeFromJsonElement(LogoutEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}
