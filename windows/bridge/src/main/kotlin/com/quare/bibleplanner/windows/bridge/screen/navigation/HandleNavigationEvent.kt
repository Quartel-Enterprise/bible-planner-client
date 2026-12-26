package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.navigation.AppBackStack

internal class HandleNavigationEvent(
    private val backStack: AppBackStack,
    private val routeRegistry: RouteRegistry,
) {
    operator fun invoke(event: NavigationEvent) {
        when (event) {
            // Why: an entry that left meanwhile is already closed.
            is NavigationEvent.Close -> routeRegistry.findRoute(event.route)?.let { route ->
                backStack.execute(NavigationCommand.Close(route))
            }
        }
    }
}
