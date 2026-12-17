package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: start and end follow the language's direction, so the default end corner is the left one in a right-to-left one.
enum class EpisodeMiniPlayerCorner(
    val isTop: Boolean,
    val isStart: Boolean,
    internal val analyticsValue: String,
) {
    TOP_START(
        isTop = true,
        isStart = true,
        analyticsValue = "top_start",
    ),
    TOP_END(
        isTop = true,
        isStart = false,
        analyticsValue = "top_end",
    ),
    BOTTOM_START(
        isTop = false,
        isStart = true,
        analyticsValue = "bottom_start",
    ),
    BOTTOM_END(
        isTop = false,
        isStart = false,
        analyticsValue = "bottom_end",
    ),
}
