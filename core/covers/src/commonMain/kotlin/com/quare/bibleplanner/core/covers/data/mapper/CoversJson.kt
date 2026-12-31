package com.quare.bibleplanner.core.covers.data.mapper

import kotlinx.serialization.json.Json

internal const val COVERS_JSON = "coversJson"

internal fun createCoversJson(): Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}
