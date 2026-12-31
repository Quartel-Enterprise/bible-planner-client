package com.quare.bibleplanner.windows.bridge.screen.bookfinale

import com.quare.bibleplanner.windows.bridge.screen.cover.BookCoverState
import kotlinx.serialization.Serializable

/*
 * Why: initialReadShare is where the color rises from, since the last chapter is already read here. coverPassages are
 * references without the book's name ("3:15–17"), the finale's only once it was seen.
 */
@Serializable
internal data class LoadedBookFinaleState(
    val bookId: String,
    val cover: BookCoverState,
    val initialReadShare: Float,
    val isFinalePlaying: Boolean,
    val areCoverAnimationsEnabled: Boolean,
    val coverPassages: List<String>,
)
