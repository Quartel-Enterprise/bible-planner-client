package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerCorner
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerDragModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit

/*
 * Why: as YouTube's mini player, a drag let go goes to the nearest corner of where it was heading, its speed carried
 * on a moment as a fling would. Carried past a side, with a third of the video out of the room, it docks there.
 */
internal class EpisodeMiniPlayerPlacementResolver {
    private val flingProjection: Duration = 200.milliseconds

    fun resolve(drag: EpisodeMiniPlayerDragModel): EpisodeMiniPlayerPlacement {
        val projectionSeconds = flingProjection.toDouble(DurationUnit.SECONDS).toFloat()
        val centerX = drag.centerX + drag.velocityX * projectionSeconds
        val centerY = drag.centerY + drag.velocityY * projectionSeconds
        val dockedCenterInset = drag.videoWidth * (HALF - DOCK_OUT_SHARE)
        val isLeft = centerX < drag.areaWidth / 2
        val isTop = centerY < drag.areaHeight / 2
        val isStart = isLeft != drag.isRightToLeft
        return EpisodeMiniPlayerPlacement(
            corner = when {
                isTop && isStart -> EpisodeMiniPlayerCorner.TOP_START
                isTop -> EpisodeMiniPlayerCorner.TOP_END
                isStart -> EpisodeMiniPlayerCorner.BOTTOM_START
                else -> EpisodeMiniPlayerCorner.BOTTOM_END
            },
            isDocked = centerX < dockedCenterInset || centerX > drag.areaWidth - dockedCenterInset,
        )
    }

    private companion object {
        const val HALF = 0.5f
        const val DOCK_OUT_SHARE = 1f / 3f
    }
}
