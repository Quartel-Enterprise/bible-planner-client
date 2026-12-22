package com.quare.bibleplanner.core.chapterlistening.data.service

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import kotlinx.browser.document
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.w3c.dom.HTMLAudioElement
import org.w3c.dom.MediaError
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

internal class BrowserChapterAudioPlayer(
    private val interruptions: BrowserAudioInterruptions,
    private val episodeVolume: BrowserEpisodeVolume,
) : ChapterAudioPlayer {
    /*
     * Why: only these mean the cached blob itself is broken, so a network error doesn't evict it; a revoked
     * URL also reads as unsupported, but the cache no longer holds it, so its eviction drops nothing.
     */
    private val unreadableFileErrorCodes = setOf(
        MediaError.MEDIA_ERR_DECODE,
        MediaError.MEDIA_ERR_SRC_NOT_SUPPORTED,
    )

    override val isSupported: Boolean = true
    override val supportsStreaming: Boolean = true

    private val eventChannel = Channel<ChapterAudioPlayerEvent>(Channel.UNLIMITED)
    override val events: Flow<ChapterAudioPlayerEvent> = eventChannel.receiveAsFlow()

    // Why: created on the first play, so checking support or opening the reader never builds an audio element.
    private val audio: HTMLAudioElement by lazy(::createAudio)
    private var loadedPath: String? = null
    private var playbackId = 0
    private var hasReportedFailure = false
    private var isEpisode = false

    /*
     * Why: loading another file drops a pause event still queued, so counting the pauses asked for would
     * drift; a pause is the browser's own only while a play is still wanted.
     */
    private var isPlayRequested = false

    override val position: Duration
        get() {
            if (loadedPath == null) return Duration.ZERO
            val seconds = audio.currentTime
            return if (seconds.isNaN()) Duration.ZERO else seconds.seconds
        }

    override fun play(
        source: ListeningAudioSource,
        position: Duration,
        speed: Float,
        playbackId: Int,
    ) {
        this.playbackId = playbackId
        // Why: only episodes stream, so the source tells them from the chapters.
        isEpisode = source is ListeningAudioSource.Stream
        applyVolume()
        // Why: a file that failed is loaded again, so a retry doesn't wait on the element's error state.
        if (loadedPath != source.location || hasReportedFailure) {
            requestPause()
            audio.src = source.location
            loadedPath = source.location
            hasReportedFailure = false
        }
        // Why: before the file's metadata loads, the browser keeps this as the position to start from.
        audio.currentTime = position.toDouble(DurationUnit.SECONDS)
        setSpeed(speed)
        isPlayRequested = true
        audio.play().catch { error ->
            onPlayRefused(
                error = error,
                startedPlaybackId = playbackId,
            )
        }
    }

    override fun seekTo(position: Duration) {
        if (loadedPath != null) audio.currentTime = position.toDouble(DurationUnit.SECONDS)
    }

    // Why: loading a new file resets the rate to the default one, so both follow the chosen speed.
    override fun setSpeed(speed: Float) {
        audio.defaultPlaybackRate = speed.toDouble()
        audio.playbackRate = speed.toDouble()
    }

    private fun applyVolume() {
        audio.volume = if (isEpisode) episodeVolume.level else 1.0
        audio.muted = isEpisode && episodeVolume.isMuted
    }

    override fun pause() {
        if (loadedPath != null) requestPause()
    }

    override fun release() {
        if (loadedPath == null) return
        loadedPath = null
        hasReportedFailure = false
        requestPause()
        audio.removeAttribute(SRC_ATTRIBUTE)
        audio.load()
    }

    private fun createAudio(): HTMLAudioElement {
        val element = document.createElement(AUDIO_TAG) as HTMLAudioElement
        element.preload = PRELOAD_AUTO
        element.listen(ENDED_EVENT) { onEnded(element) }
        element.listen(ERROR_EVENT) { reportFailure(element.error) }
        element.listen(PAUSE_EVENT) { onPaused(element) }
        episodeVolume.onChange = ::applyVolume
        return element
    }

    // Why: an end queued before a play that seeks back arrives once the element has left the end.
    private fun onEnded(element: HTMLAudioElement) {
        if (loadedPath != null && !hasReportedFailure && element.ended) send(ChapterAudioPlayerEvent.Ended(playbackId))
    }

    private fun requestPause() {
        isPlayRequested = false
        if (!audio.paused) audio.pause()
    }

    /*
     * Why: a mobile browser pauses the element itself for a call or another app's audio, which the
     * controller must hear of to stop showing the chapter as playing; a pause event that arrives after a
     * new play already resumed the element is stale.
     */
    private fun onPaused(element: HTMLAudioElement) {
        if (!isPlayRequested || !element.paused || element.ended) return
        if (loadedPath == null || hasReportedFailure) return
        interruptions.interrupt(AudioInterruptionModel.PAUSE_REQUESTED)
    }

    /*
     * Why: a play cut short by a pause or another file is no failure, and one the browser refuses until the
     * person interacts with the page leaves the session paused rather than playing in silence.
     */
    private fun onPlayRefused(
        error: Throwable,
        startedPlaybackId: Int,
    ) {
        if (error.asDynamic().name != NOT_ALLOWED_ERROR) return
        // Why: a refusal of an earlier play that settles late must not pause the one started since.
        if (startedPlaybackId != playbackId || loadedPath == null) return
        Logger.w { "The browser refused to play the chapter audio until the page is used" }
        interruptions.interrupt(AudioInterruptionModel.PAUSE_REQUESTED)
    }

    private fun reportFailure(error: MediaError?) {
        if (loadedPath == null || hasReportedFailure) return
        // Why: the path stays loaded, so the position read right after keeps where a retry resumes.
        hasReportedFailure = true
        Logger.e { "Could not play the chapter audio: ${error?.code}" }
        send(
            ChapterAudioPlayerEvent.Failed(
                playbackId = playbackId,
                isFileUnreadable = error?.code in unreadableFileErrorCodes,
            ),
        )
    }

    private fun send(event: ChapterAudioPlayerEvent) {
        eventChannel.trySend(event)
    }

    private fun HTMLAudioElement.listen(
        type: String,
        onEvent: () -> Unit,
    ) {
        addEventListener(
            type = type,
            callback = { onEvent() },
        )
    }

    private companion object {
        const val AUDIO_TAG = "audio"
        const val SRC_ATTRIBUTE = "src"
        const val PRELOAD_AUTO = "auto"
        const val ENDED_EVENT = "ended"
        const val ERROR_EVENT = "error"
        const val PAUSE_EVENT = "pause"
        const val NOT_ALLOWED_ERROR = "NotAllowedError"
    }
}
