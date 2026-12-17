package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerCorner
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: the watch page lands its stage where the mini player's video rests. The page's entry has a ViewModel store of
 * its own, so it can't reach the root's mini player ViewModel; the root's overlay hands its placement over here.
 */
internal object EpisodeMiniVideoPlacement {
    var placement by mutableStateOf(
        EpisodeMiniPlayerPlacement(
            corner = EpisodeMiniPlayerCorner.BOTTOM_END,
            isDocked = false,
        ),
    )
}

/*
 * Why: when the watch page minimizes, its stage flies onto the mini player's video, so the video then shows in place
 * rather than enter as it does when an episode starts. The mini player comes back as soon as the page starts leaving,
 * so the video waits unseen (isFlying) until the stage lands and the page goes. Set as the minimize starts, cleared
 * when the page leaves or stays (a back gesture let go).
 */
internal object EpisodeMiniVideoArrival {
    // Why: the mini player shows a frame or two after the page goes; one that doesn't (a stopped episode) never lands.
    private val landingWindow: Duration = 1.seconds
    private var isLanding = false
    private var landedAt: TimeMark? = null

    var isFlying by mutableStateOf(false)
        private set

    fun land() {
        isLanding = true
        landedAt = null
        isFlying = true
    }

    fun cancel() {
        isLanding = false
        landedAt = null
        isFlying = false
    }

    fun landed() {
        if (isFlying) landedAt = TimeSource.Monotonic.markNow()
        isFlying = false
    }

    // Why: only a video that shows right after the stage landed takes its place; any later one enters as usual.
    fun consume(): Boolean {
        val isLandingNow = isLanding && landedAt?.let { mark -> mark.elapsedNow() < landingWindow } != false
        isLanding = false
        landedAt = null
        return isLandingNow
    }
}
