package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: how an episode's link left the app, as the analytics event reports it.
enum class EpisodeLinkShareMethod(
    val analyticsValue: String,
) {
    SHARE_SHEET("share_sheet"),
    CLIPBOARD("copy"),
}
