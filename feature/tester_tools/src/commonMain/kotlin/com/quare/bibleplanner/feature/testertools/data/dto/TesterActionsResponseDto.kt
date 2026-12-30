package com.quare.bibleplanner.feature.testertools.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TesterActionsResponseDto(
    @SerialName("is_pro") val isPro: Boolean,
    @SerialName("quotas") val quotas: List<TesterQuotaUsageDto>,
)
