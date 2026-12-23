package com.quare.bibleplanner.core.watch.domain.audio

/*
 * Why: with the screen off the watch sleeps as soon as an episode ends, which would freeze the countdown and play the
 * next one minutes later, when something else wakes it. It lasts until the next episode had time to start.
 */
fun interface KeepWatchAwake {
    operator fun invoke()
}
