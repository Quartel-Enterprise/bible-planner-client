package com.quare.bibleplanner.windows.bridge.screen.bookfinale

import kotlinx.serialization.Serializable

@Serializable
internal data class BookFinaleState(
    val loaded: LoadedBookFinaleState?,
)
