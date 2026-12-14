package com.quare.bibleplanner.core.model.navigation

/*
 * Why: an overlay steps aside while a page, or an overlay that hides the ones below it, is above it, so a sheet never
 * covers the page opened from it.
 */
data class RootOverlay<T : Any>(
    val entry: T,
    val isShown: Boolean,
)
