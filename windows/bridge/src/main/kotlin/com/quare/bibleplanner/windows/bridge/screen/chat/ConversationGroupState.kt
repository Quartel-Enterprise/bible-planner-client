package com.quare.bibleplanner.windows.bridge.screen.chat

import kotlinx.serialization.Serializable

// Why: month, from 1, and year are those of a Month, and null for the others.
@Serializable
internal data class ConversationGroupState(
    val kind: ConversationGroupKind,
    val month: Int?,
    val year: Int?,
    val conversations: List<ConversationState>,
)
