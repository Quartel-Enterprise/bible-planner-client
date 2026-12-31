package com.quare.bibleplanner.core.backgroundwork.domain

// Why: a chapter or an episode an interruption (a call) paused goes on by itself after it, so it is still in progress.
fun interface IsListeningInProgress {
    operator fun invoke(): Boolean
}
