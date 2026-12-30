package com.quare.bibleplanner.core.devsignin.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DevSignInRequestDto(
    @SerialName("secret") val secret: String,
    @SerialName("account") val account: String,
)
