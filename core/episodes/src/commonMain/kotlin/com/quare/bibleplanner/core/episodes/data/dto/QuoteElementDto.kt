package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("quote")
internal data class QuoteElementDto(
    @SerialName("text") val text: String,
    @SerialName("reference") val reference: String?,
    @SerialName("from") override val from: AnchorDto,
    @SerialName("to") override val to: AnchorDto,
) : ElementDto
