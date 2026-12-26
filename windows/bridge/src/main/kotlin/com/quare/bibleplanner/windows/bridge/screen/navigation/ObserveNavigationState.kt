package com.quare.bibleplanner.windows.bridge.screen.navigation

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

internal class ObserveNavigationState(
    private val backStack: AppBackStack,
    private val routeRegistry: RouteRegistry,
) {
    /*
     * Why: the shared code opens routes this app doesn't draw yet (the reader, the login nudge after a day is marked).
     * One of those leaves the stack at once, or it would cover the screen below with nothing to close it.
     */
    operator fun invoke(): Flow<NavigationState> = backStack.entries.mapNotNull { routes ->
        val kinds = routes.map { route -> route.toRouteKindOrNull() }
        if (kinds.last() == null) {
            Logger.w { "The Windows app doesn't draw ${routes.last()::class.simpleName} yet" }
            backStack.execute(NavigationCommand.NavigateBackFrom(routes.last()))
            return@mapNotNull null
        }
        val ids = routeRegistry.update(routes)
        NavigationState(
            ids.zip(kinds).mapNotNull { (id, kind) ->
                kind?.let {
                    RouteState(
                        id = id,
                        kind = kind,
                    )
                }
            },
        )
    }
}
