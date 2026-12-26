package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import kotlinx.serialization.Serializable

@Serializable
internal data class BookDetailsState(
    val loaded: LoadedBookDetailsState?,
)
