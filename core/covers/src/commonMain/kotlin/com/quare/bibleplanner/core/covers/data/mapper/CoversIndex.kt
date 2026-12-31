package com.quare.bibleplanner.core.covers.data.mapper

import com.quare.bibleplanner.core.covers.data.dto.BookCoverVersesDto
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val indexSerializer = MapSerializer(
    keySerializer = String.serializer(),
    valueSerializer = BookCoverVersesDto.serializer(),
)

// Why: an object with each book's passages, whose keys come in the order of the packs' lines, which the map keeps.
internal fun Json.decodeCoversIndex(indexJson: String): Map<String, BookCoverVersesDto> =
    decodeFromString(indexSerializer, indexJson)
