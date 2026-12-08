package com.quare.bibleplanner.feature.episodes.presentation.model

internal enum class EpisodeLockReason(
    val analyticsValue: String,
) {
    SIGNED_OUT("signed_out"),
    NOT_PRO("not_pro"),
}
