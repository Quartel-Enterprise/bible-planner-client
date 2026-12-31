package com.quare.bibleplanner.core.covers.data.mapper

import com.quare.bibleplanner.core.covers.data.model.CoverKey
import com.quare.bibleplanner.core.covers.domain.model.CoverKind

internal const val COVERS_INDEX_PATH = "index.json"
internal const val BOOK_COVERS_PACK_PATH = "book-covers.txt"
internal const val SERIES_COVERS_PACK_PATH = "covers.txt"

// Why: a cover's place under its version, on the device and, for a wide one, in the published files too.
internal fun CoverKey.toPath(): String = "${kind.folder}/$book.json"

internal fun CoverKey.toGreyPath(): String = "${kind.folder}/$book.grey.json"

// Why: a series' cover is always in full color.
internal val CoverKind.hasGreyCopy: Boolean
    get() = this != CoverKind.SERIES

private val CoverKind.folder: String
    get() = when (this) {
        CoverKind.BOOK -> "book-covers"
        CoverKind.BOOK_HEADER -> "book-headers"
        CoverKind.SERIES -> "covers"
    }
