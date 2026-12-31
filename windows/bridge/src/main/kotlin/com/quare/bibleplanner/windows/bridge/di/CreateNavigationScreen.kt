package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.navigation.hostBridgeBackStack
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.navigation.HandleNavigationEvent
import com.quare.bibleplanner.windows.bridge.screen.navigation.NavigationEvent
import com.quare.bibleplanner.windows.bridge.screen.navigation.NavigationState
import com.quare.bibleplanner.windows.bridge.screen.navigation.ObserveNavigationState
import com.quare.bibleplanner.windows.bridge.screen.navigation.RouteRegistry
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.Json
import org.koin.core.Koin

internal fun createNavigationScreen(
    koin: Koin,
    json: Json,
    routeRegistry: RouteRegistry,
): BridgeScreen {
    val backStack = koin.get<AppBackStack>()
    val scope = MainScope()
    scope.hostBridgeBackStack(
        backStack = backStack,
        navigator = koin.get(),
        trackDestination = koin.get(),
        shouldShowBibleUpdatePrompt = koin.get(),
    )
    val observeNavigationState = ObserveNavigationState(
        backStack = backStack,
        routeRegistry = routeRegistry,
    )
    val handleNavigationEvent = HandleNavigationEvent(
        backStack = backStack,
        routeRegistry = routeRegistry,
        trackDestination = koin.get(),
        trackEvent = koin.get(),
    )
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = observeNavigationState(),
            scope = scope,
        ),
        encodeState = { state -> json.encodeToJsonElement(NavigationState.serializer(), state) },
        watchActions = {},
        handleEvent = { event ->
            handleNavigationEvent(json.decodeFromJsonElement(NavigationEvent.serializer(), event))
        },
        clear = scope::cancel,
    )
}
