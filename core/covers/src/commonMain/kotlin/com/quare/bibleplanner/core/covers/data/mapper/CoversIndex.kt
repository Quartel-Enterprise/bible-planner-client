package com.quare.bibleplanner.core.covers.data.mapper

import com.quare.bibleplanner.core.covers.data.dto.BookCoverVersesDto
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val indexSerializer = MapSerializer(
    keySerializer = String.serializer(),
    valueSerializer = BookCoverVersesDto.serializer(),
)

// Why: a book names its files on the device, so nothing but a slug may reach their paths.
private val slugPattern = Regex("[a-z0-9-]+")

// Why: an object with each book's passages, whose keys come in the order of the packs' lines, which the map keeps.
internal fun Json.decodeCoversIndex(indexJson: String): Map<String, BookCoverVersesDto> =
    decodeFromString(indexSerializer, indexJson).also { index ->
        check(index.keys.all(slugPattern::matches)) { "The covers' index names a book that is no slug" }
    }
