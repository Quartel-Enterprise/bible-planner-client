package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: where on the watch page an episode's link was shared from, as the analytics event reports it.
enum class EpisodeLinkShareSource(
    val analyticsValue: String,
) {
    SHARE_BUTTON("share_button"),
    SHARE_POPOVER("share_popover"),
    CONTEXT_MENU("context_menu"),
}
