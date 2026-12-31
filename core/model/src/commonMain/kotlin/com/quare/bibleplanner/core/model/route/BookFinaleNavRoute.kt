package com.quare.bibleplanner.core.model.route

import com.quare.bibleplanner.core.model.navigation.OneShotRoute
import kotlinx.serialization.Serializable

@Serializable
data class BookFinaleNavRoute(
    val bookId: String,
) : NavRoute,
    OneShotRoute
