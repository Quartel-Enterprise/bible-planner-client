package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.core.model.route.MainNavRouteDestination

internal enum class MainTab(
    val destination: MainNavRouteDestination,
) {
    Plans(MainNavRouteDestination.Plans),
    Books(MainNavRouteDestination.Books),
    Episodes(MainNavRouteDestination.Episodes),
    Profile(MainNavRouteDestination.Profile),
}
