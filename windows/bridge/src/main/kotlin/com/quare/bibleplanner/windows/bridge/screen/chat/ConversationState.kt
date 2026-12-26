package com.quare.bibleplanner.windows.bridge.screen.chat

import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeState
import kotlinx.serialization.Serializable

@Serializable
internal data class ConversationState(
    val id: String,
    val title: String,
    val preview: String?,
    val lastActive: RelativeTimeState,
    val isActive: Boolean,
)
