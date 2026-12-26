package com.quare.bibleplanner.windows.bridge.screen.profile

import kotlinx.serialization.Serializable

@Serializable
internal data class AnnotationsSummaryState(
    val highlightCount: Int,
    val savedCount: Int,
    val noteCount: Int,
    val otherVersions: List<OtherVersionCountState>,
)
