package com.quare.bibleplanner.core.chapterlistening.domain.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration

// Why: an owner's view of the shared player, which reaches it only while that owner holds the focus.
internal class OwnedChapterAudioPlayer(
    private val owner: ListeningAudioOwner,
    private val focus: ListeningAudioFocus,
) : ChapterAudioPlayer {
    override val isSupported: Boolean get() = focus.isSupported
    override val supportsStreaming: Boolean get() = focus.supportsStreaming
    override val events: Flow<ChapterAudioPlayerEvent> = focus.observePlayerEvents(owner)
    override val position: Duration get() = focus.readPosition(owner)

    override fun play(
        source: ListeningAudioSource,
        position: Duration,
        speed: Float,
        playbackId: Int,
    ) {
        focus.play(
            owner = owner,
            source = source,
            position = position,
            speed = speed,
            playbackId = playbackId,
        )
    }

    override fun seekTo(position: Duration) {
        focus.runIfOwner(owner) { seekTo(position) }
    }

    override fun setSpeed(speed: Float) {
        focus.runIfOwner(owner) { setSpeed(speed) }
    }

    override fun pause() {
        focus.runIfOwner(owner) { pause() }
    }

    override fun release() {
        focus.runIfOwner(owner) { release() }
    }
}
