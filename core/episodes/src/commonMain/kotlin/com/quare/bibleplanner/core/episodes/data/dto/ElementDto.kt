package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.Serializable

// Why: the closed set of on-screen elements the media pipeline draws; its "type" field names the subclass.
@Serializable
internal sealed interface ElementDto {
    val from: AnchorDto
    val to: AnchorDto
}
