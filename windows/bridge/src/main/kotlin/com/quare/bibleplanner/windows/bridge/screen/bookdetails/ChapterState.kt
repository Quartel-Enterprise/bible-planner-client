package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import kotlinx.serialization.Serializable

@Serializable
internal data class ChapterState(
    val number: Int,
    val isRead: Boolean,
)
