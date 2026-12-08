package com.quare.bibleplanner.core.episodes.data.mapper

import kotlinx.serialization.json.Json

internal const val EPISODES_JSON = "episodesJson"

// Why: optional fields may be left out of a published file or a function's answer, not only written as null.
internal fun createEpisodesJson(json: Json): Json = Json(json) { explicitNulls = false }
