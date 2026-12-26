package com.quare.bibleplanner.windows.bridge.screen.dialog

import kotlinx.serialization.Serializable

@Serializable
internal data class NotesLimitState(
    val maxFreeNotesAmount: Int,
    val type: String,
)
