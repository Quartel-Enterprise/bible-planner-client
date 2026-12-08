package com.quare.bibleplanner.core.chapterlistening.domain.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration

interface ChapterAudioPlayer {
    val isSupported: Boolean

    // Why: only a player that can stream a remote URL plays episodes; the desktop one decodes local MP3 files only.
    val supportsStreaming: Boolean
    val events: Flow<ChapterAudioPlayerEvent>
    val position: Duration

    fun play(
        source: ListeningAudioSource,
        position: Duration,
        speed: Float,
        playbackId: Int,
    )

    fun seekTo(position: Duration)

    fun setSpeed(speed: Float)

    fun pause()

    fun release()
}
