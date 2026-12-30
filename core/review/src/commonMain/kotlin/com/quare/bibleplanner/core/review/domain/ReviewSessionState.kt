package com.quare.bibleplanner.core.review.domain

internal data class ReviewSessionState(
    val startedAt: Long,
    val leftAt: Long?,
    val isInterrupted: Boolean,
)
