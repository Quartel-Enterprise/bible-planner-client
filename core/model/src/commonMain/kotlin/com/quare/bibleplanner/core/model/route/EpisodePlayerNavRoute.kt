package com.quare.bibleplanner.core.model.route

import kotlinx.serialization.Serializable

// Why: bookId holds a BookId name as a String to keep the route serializable, as EpisodeSeriesNavRoute does.
@Serializable
data class EpisodePlayerNavRoute(
    val bookId: String,
    val episodeNumber: Int,
) : NavRoute
