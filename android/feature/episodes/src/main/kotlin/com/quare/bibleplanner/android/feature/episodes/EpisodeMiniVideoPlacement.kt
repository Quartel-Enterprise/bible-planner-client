package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerCorner
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement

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
    private var isLanding = false

    var isFlying by mutableStateOf(false)
        private set

    fun land() {
        isLanding = true
        isFlying = true
    }

    fun cancel() {
        isLanding = false
        isFlying = false
    }

    fun landed() {
        isFlying = false
    }

    fun consume(): Boolean = isLanding.also { isLanding = false }
}
