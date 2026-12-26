package com.quare.bibleplanner.windows.bridge.screen.navigation

import kotlinx.serialization.Serializable

@Serializable
internal data class RouteState(
    val id: Int,
    val kind: RouteKind,
)
