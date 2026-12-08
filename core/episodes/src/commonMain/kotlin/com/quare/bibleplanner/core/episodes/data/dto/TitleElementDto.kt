package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("title")
internal data class TitleElementDto(
    @SerialName("kicker") val kicker: String?,
    @SerialName("title") val title: String,
    @SerialName("reference") val reference: String?,
    @SerialName("from") override val from: AnchorDto,
    @SerialName("to") override val to: AnchorDto,
) : ElementDto
