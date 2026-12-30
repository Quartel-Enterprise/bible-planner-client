package com.quare.bibleplanner.core.devsignin.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DevSignInResponseDto(
    @SerialName("token_hash") val tokenHash: String,
)
