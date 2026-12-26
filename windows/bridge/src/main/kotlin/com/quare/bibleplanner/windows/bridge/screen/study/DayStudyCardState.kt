package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

// Why: offer is null while it loads, and phase is the step of the study being generated, from 0, null for none.
@Serializable
internal data class DayStudyCardState(
    val offer: StudyOfferState?,
    val phase: Int?,
    val isOpening: Boolean,
)
