package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: a drag of the mini player let go, in whatever unit the platform measures (points, pixels), each UI having its
 * own room for it: the video's center within the room the mini player may use (from its top start), the drag's speed per
 * second, and the room's and the video's size. A docked video is dragged from its center on the side's edge.
 */
data class EpisodeMiniPlayerDragModel(
    val centerX: Float,
    val centerY: Float,
    val velocityX: Float,
    val velocityY: Float,
    val areaWidth: Float,
    val areaHeight: Float,
    val videoWidth: Float,
    val isRightToLeft: Boolean,
)
