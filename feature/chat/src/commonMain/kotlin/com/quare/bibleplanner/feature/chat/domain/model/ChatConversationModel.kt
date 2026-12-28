package com.quare.bibleplanner.feature.chat.domain.model

import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlin.time.Instant

data class ChatConversationModel(
    val id: String,
    val title: String,
    val preview: String?,
    val contextLabel: String?,
    val planDay: ChatPlanDayModel?,
    val chapter: ChapterLocationModel?,
    val updatedAt: Instant,
)
