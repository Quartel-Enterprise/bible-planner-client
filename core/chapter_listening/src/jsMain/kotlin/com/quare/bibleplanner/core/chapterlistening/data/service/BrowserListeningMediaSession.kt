package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.browser.window
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.time.DurationUnit

/*
 * Why: the Media Session API shows the chapter in the browser's and the system's media controls and
 * passes their buttons and media keys on; a browser without it still plays, with no outside controls.
 */
internal class BrowserListeningMediaSession(
    browserAudioInterruptions: BrowserAudioInterruptions,
) : ListeningMediaSession {
    private val commandChannel = Channel<ListeningRemoteCommand>(Channel.UNLIMITED)
    override val commands: Flow<ListeningRemoteCommand> = commandChannel.receiveAsFlow()

    // Why: a tab asks for no audio focus, so it only hears of a refused play or a pause the browser made itself.
    override val interruptions: Flow<AudioInterruptionModel> = browserAudioInterruptions.interruptions

    private val mediaSession: dynamic
        get() = window.navigator.asDynamic().mediaSession

    // Why: the time shown counts the verses at the chosen speed, not the file, so the scrubber only displays it.
    private val actionCommands: Map<String, ListeningRemoteCommand> = mapOf(
        "play" to ListeningRemoteCommand.Play,
        "pause" to ListeningRemoteCommand.Pause,
        "stop" to ListeningRemoteCommand.Stop,
        "nexttrack" to ListeningRemoteCommand.NextVerse,
        "previoustrack" to ListeningRemoteCommand.PreviousVerse,
    )
    private var isActive = false

    // Why: the position is republished every second, and a new metadata object makes the system redraw its controls.
    private var shownMetadata: Pair<String, String>? = null

    override fun requestActivation(): Boolean {
        if (isActive || !hasMediaSession()) return true
        isActive = true
        actionCommands.forEach { (action, command) ->
            setActionHandler(action) { commandChannel.trySend(command) }
        }
        return true
    }

    override fun update(nowPlaying: NowPlayingModel) {
        if (!hasMediaSession()) return
        val metadata = nowPlaying.chapterTitle to nowPlaying.subtitle
        if (metadata != shownMetadata) {
            shownMetadata = metadata
            // Why: a browser with the session but no metadata constructor still takes the buttons and the state.
            runCatching {
                mediaSession.metadata = createMetadata(
                    title = nowPlaying.chapterTitle,
                    artist = nowPlaying.subtitle,
                )
            }
        }
        mediaSession.playbackState = if (nowPlaying.isPlaying) PLAYING_STATE else PAUSED_STATE
        val total = nowPlaying.time.total.toDouble(DurationUnit.SECONDS)
        // Why: a chapter still loading must not show the timeline of the one before it.
        if (!nowPlaying.isAudioLoaded || total <= 0.0) {
            runCatching { mediaSession.setPositionState(null) }
            return
        }
        val positionState: dynamic = js("({})")
        positionState.duration = total
        positionState.position = nowPlaying.time.elapsed
            .toDouble(DurationUnit.SECONDS)
            .coerceIn(0.0, total)
        // Why: a browser refuses a position state it finds inconsistent, which must not stop the playback.
        runCatching { mediaSession.setPositionState(positionState) }
    }

    // Why: the chapter shows from the moment it starts loading, before any play activates the session.
    override fun deactivate() {
        if (!hasMediaSession()) return
        if (isActive) {
            isActive = false
            actionCommands.keys.forEach { action ->
                setActionHandler(
                    action = action,
                    handler = null,
                )
            }
        }
        runCatching { mediaSession.setPositionState(null) }
        shownMetadata = null
        mediaSession.metadata = null
        mediaSession.playbackState = NONE_STATE
    }

    // Why: a browser throws for an action it doesn't support, which must not keep the others from working.
    private fun setActionHandler(
        action: String,
        handler: ((dynamic) -> Unit)?,
    ) {
        runCatching { mediaSession.setActionHandler(action, handler) }
    }

    private fun hasMediaSession(): Boolean = mediaSession != null

    private fun createMetadata(
        title: String,
        artist: String,
    ): dynamic {
        val init: dynamic = js("({})")
        init.title = title
        init.artist = artist
        return MediaMetadata(init)
    }

    private companion object {
        const val PLAYING_STATE = "playing"
        const val PAUSED_STATE = "paused"
        const val NONE_STATE = "none"
    }
}

// Why: the Kotlin/JS DOM bindings don't declare the Media Session API's metadata class.
private external class MediaMetadata(
    init: dynamic,
)
