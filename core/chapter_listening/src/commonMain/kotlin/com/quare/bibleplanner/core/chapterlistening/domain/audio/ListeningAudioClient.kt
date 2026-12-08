package com.quare.bibleplanner.core.chapterlistening.domain.audio

internal fun interface ListeningAudioClient {
    // Why: called while the client still owns the player, so its pause reads the real position and really pauses.
    fun onReplaced()
}
