package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

@Serializable
internal data class OutlineSectionState(
    val startVerse: Int,
    val endVerse: Int,
    val title: String,
)
