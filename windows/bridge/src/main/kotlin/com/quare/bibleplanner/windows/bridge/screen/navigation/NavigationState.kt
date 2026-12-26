package com.quare.bibleplanner.windows.bridge.screen.navigation

import kotlinx.serialization.Serializable

@Serializable
internal data class NavigationState(
    val routes: List<RouteState>,
)
