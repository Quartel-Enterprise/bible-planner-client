package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

/*
 * Why: the series of a book's page. isVisible is false where there is none to say anything about; one that is neither
 * coming soon nor loaded is still loading, and holds its place so the chapters under it don't move when it comes.
 */
@Serializable
internal data class BookSeriesState(
    val isVisible: Boolean,
    val isComingSoon: Boolean,
    val loaded: LoadedBookSeriesState?,
)
