package com.quare.bibleplanner.windows.bridge.screen.navigation

import androidx.navigation3.runtime.NavKey

/*
 * Why: C# names an entry of the back stack by a number and gives it back to open its screen, so it never builds a route
 * the ViewModel would fail to read. A route keeps its id while it stays on the stack.
 */
internal class RouteRegistry {
    private val idsByRoute = LinkedHashMap<NavKey, Int>()
    private var lastId = 0

    fun update(routes: List<NavKey>): List<Int> {
        idsByRoute.keys.retainAll(routes.toSet())
        return routes.map { route -> idsByRoute.getOrPut(route) { ++lastId } }
    }

    fun findRoute(id: Int): NavKey? = idsByRoute.entries.find { entry -> entry.value == id }?.key

    inline fun <reified Route : NavKey> requireRouteOf(id: Int?): Route {
        val route = requireRoute(id)
        require(route is Route) { "The route $id is a ${route::class.simpleName}, not a ${Route::class.simpleName}" }
        return route
    }

    fun requireRoute(id: Int?): NavKey = requireNotNull(
        idsByRoute.entries.find { entry ->
            entry.value == id
        },
    ) { "The route $id is not on the stack" }.key
}
