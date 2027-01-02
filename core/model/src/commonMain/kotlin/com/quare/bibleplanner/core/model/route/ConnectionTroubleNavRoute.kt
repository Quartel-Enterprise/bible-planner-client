package com.quare.bibleplanner.core.model.route

import kotlinx.serialization.Serializable

// Why: causeName is the ConnectionFailureCause of the screen that opened it, told until the app knows better.
@Serializable
data class ConnectionTroubleNavRoute(
    val causeName: String?,
) : NavRoute
