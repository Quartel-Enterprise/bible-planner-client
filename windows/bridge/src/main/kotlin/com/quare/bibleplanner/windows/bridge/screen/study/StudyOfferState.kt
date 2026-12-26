package com.quare.bibleplanner.windows.bridge.screen.study

import kotlinx.serialization.Serializable

/*
 * Why: a study not on screen yet: one to generate, one that exists or one past the free limit. remainingFree is null
 * when it isn't known or counts for nothing, and freeLimit while the quota loads.
 */
@Serializable
internal data class StudyOfferState(
    val kind: StudyOfferKind,
    val isPro: Boolean,
    val remainingFree: Int?,
    val freeLimit: Int?,
)
