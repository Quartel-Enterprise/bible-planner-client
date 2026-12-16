package com.quare.bibleplanner.feature.episodes.presentation.helper

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the 5 seconds before the next episode plays by itself, told second by second (null once it stops) so the card
 * shows them; a new start replaces the countdown under way.
 */
internal class EpisodeCountdown(
    private val scope: CoroutineScope,
    private val onSecondsLeft: (Int?) -> Unit,
) {
    private val step: Duration = 1.seconds
    private var job: Job? = null

    fun start(onEnd: () -> Unit) {
        job?.cancel()
        job = scope.launch {
            for (secondsLeft in COUNTDOWN_SECONDS downTo 1) {
                onSecondsLeft(secondsLeft)
                delay(step)
            }
            onEnd()
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        onSecondsLeft(null)
    }

    private companion object {
        const val COUNTDOWN_SECONDS = 5
    }
}
