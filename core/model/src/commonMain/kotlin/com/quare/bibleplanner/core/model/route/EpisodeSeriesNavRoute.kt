package com.quare.bibleplanner.core.model.route

import kotlinx.serialization.Serializable

// Why: bookId holds a BookId name as a String to keep the route serializable, as BookDetailsNavRoute does.
@Serializable
data class EpisodeSeriesNavRoute(
    val bookId: String,
) : NavRoute
