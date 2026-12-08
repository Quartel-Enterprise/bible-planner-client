package com.quare.bibleplanner.feature.books.presentation.model

// Why: null when there is nothing to change: the list has no card size, and the first and last densities have no further step.
internal fun BookLayoutFormat.getZoomedOrNull(zoom: BookGridZoom): BookLayoutFormat? {
    if (!isGrid) return null
    val step = when (zoom) {
        BookGridZoom.LargerCards -> -1
        BookGridZoom.SmallerCards -> 1
    }
    return BookLayoutFormat.entries.getOrNull(ordinal + step)?.takeIf { it.isGrid }
}
