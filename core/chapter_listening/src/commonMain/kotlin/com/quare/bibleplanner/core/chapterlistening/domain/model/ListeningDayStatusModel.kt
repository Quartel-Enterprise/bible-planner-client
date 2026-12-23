package com.quare.bibleplanner.core.chapterlistening.domain.model

import com.quare.bibleplanner.core.model.book.ChapterLocationModel

data class ListeningDayStatusModel(
    val isUnlimited: Boolean,
    val rewardedRemainingToday: Int,
    val freeRemainingToday: Int,
    val allowance: ListeningAllowanceModel,
    val unlockedChapters: Set<ChapterLocationModel>,
)
