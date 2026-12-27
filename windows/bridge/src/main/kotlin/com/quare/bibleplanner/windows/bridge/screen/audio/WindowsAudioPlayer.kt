package com.quare.bibleplanner.windows.bridge.screen.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: the app plays with Windows' own player, which streams an episode and decodes both formats. It reports where it
 * is a few times a second, while the shared code asks for the position far more often to follow the words, so the time
 * since the last report is added to it.
 */
internal class WindowsAudioPlayer(
    private val queue: AudioCommandQueue,
    private val timeSource: TimeSource,
) : ChapterAudioPlayer {
    override val isSupported: Boolean = true
    override val supportsStreaming: Boolean = true

    private val eventChannel = Channel<ChapterAudioPlayerEvent>(Channel.UNLIMITED)
    override val events: Flow<ChapterAudioPlayerEvent> = eventChannel.receiveAsFlow()

    // Why: reports stop when the app hangs, and a voice nobody hears must not go on.
    private val longestSilence: Duration = 1.seconds
    private var hasSource = false
    private var take = 0
    private var speed = 1f
    private var reportedPosition = Duration.ZERO
    private var reportedAt: TimeMark? = null

    override val position: Duration
        get() {
            val elapsed = reportedAt?.elapsedNow() ?: Duration.ZERO
            return reportedPosition + elapsed.coerceAtMost(longestSilence) * speed.toDouble()
        }

    override fun play(
        source: ListeningAudioSource,
        position: Duration,
        speed: Float,
        playbackId: Int,
    ) {
        this.speed = speed
        hasSource = true
        stand(position)
        queue.send(
            AudioCommand.Play(
                playbackId = playbackId,
                take = take,
                file = (source as? ListeningAudioSource.File)?.path,
                url = (source as? ListeningAudioSource.Stream)?.url,
                position = position.inWholeMilliseconds,
                speed = speed,
            ),
        )
    }

    override fun seekTo(position: Duration) {
        if (!hasSource) return
        stand(position)
        queue.send(
            AudioCommand.Seek(
                take = take,
                position = position.inWholeMilliseconds,
            ),
        )
    }

    override fun setSpeed(speed: Float) {
        if (speed == this.speed) return
        stand(position)
        this.speed = speed
        queue.send(
            AudioCommand.SetSpeed(
                take = take,
                speed = speed,
            ),
        )
    }

    override fun pause() {
        stand(position)
        queue.send(AudioCommand.Pause(take))
    }

    override fun release() {
        hasSource = false
        stand(Duration.ZERO)
        queue.send(AudioCommand.Release)
    }

    fun onPosition(event: AudioEvent.Position) {
        if (event.take != take) return
        reportedPosition = event.position.milliseconds
        reportedAt = if (event.isAdvancing) timeSource.markNow() else null
    }

    fun onEnded(event: AudioEvent.Ended) {
        eventChannel.trySend(ChapterAudioPlayerEvent.Ended(event.playbackId))
    }

    fun onFailed(event: AudioEvent.Failed) {
        eventChannel.trySend(
            ChapterAudioPlayerEvent.Failed(
                playbackId = event.playbackId,
                isFileUnreadable = event.isFileUnreadable,
            ),
        )
    }

    // Why: the position stays there until the app says the voice goes on from it.
    private fun stand(position: Duration) {
        take++
        reportedPosition = position
        reportedAt = null
    }
}
