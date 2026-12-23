package com.quare.bibleplanner.core.chapterlistening.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ListeningAccountStatusDto(
    @SerialName("is_unlimited") val isUnlimited: Boolean,
    @SerialName("free_daily_limit") val freeDailyLimit: Int,
    @SerialName("free_remaining_today") val freeRemainingToday: Int,
    @SerialName("rewarded_daily_limit") val rewardedDailyLimit: Int,
    @SerialName("rewarded_remaining_today") val rewardedRemainingToday: Int,
    @SerialName("unlocked_chapters") val unlockedChapters: List<ListeningAccountUnlockDto>,
)
