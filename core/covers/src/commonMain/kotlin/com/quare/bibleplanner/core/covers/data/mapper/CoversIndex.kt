package com.quare.bibleplanner.core.covers.data.mapper

import com.quare.bibleplanner.core.covers.data.dto.BookCoverVersesDto
import com.quare.bibleplanner.core.covers.data.dto.CoversIndexDto
import kotlinx.serialization.json.Json

// Why: a book names its files on the device, so nothing but a slug may reach their paths.
private val slugPattern = Regex("[a-z0-9-]+")

// Why: each book's passages by its slug, in the order of the packs' lines, which the map keeps.
internal fun Json.decodeCoversIndex(indexJson: String): Map<String, BookCoverVersesDto> {
    val books = decodeFromString(CoversIndexDto.serializer(), indexJson).books
    val index = books.associateBy(BookCoverVersesDto::book)
    check(index.size == books.size) { "The covers' index names a book twice" }
    check(index.keys.all(slugPattern::matches)) { "The covers' index names a book that is no slug" }
    return index
}
