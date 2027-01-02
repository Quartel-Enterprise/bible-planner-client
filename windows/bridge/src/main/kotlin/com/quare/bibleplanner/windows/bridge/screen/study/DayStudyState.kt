package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

/*
 * Why: at most one of phase, failure and study is what the page shows, in that order, and the offer when there is none.
 * passageLabel is null while the day's passages load, and offer while the card does.
 */
@Serializable
internal data class DayStudyState(
    val passageLabel: String?,
    val offer: StudyOfferState?,
    val phase: Int?,
    val failure: StudyFailureState?,
    val study: DayStudyContentState?,
    val isOpening: Boolean,
)
