package com.quare.bibleplanner.feature.testertools.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TesterQuotaUsageDto(
    @SerialName("quota") val quota: String,
    @SerialName("used") val used: Int,
    @SerialName("limit") val limit: Int,
)
