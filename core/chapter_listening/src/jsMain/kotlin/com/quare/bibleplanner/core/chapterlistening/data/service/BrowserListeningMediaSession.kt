package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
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
        // Why: an episode keeps them too, since media keys and headsets only send next and previous.
        "nexttrack" to ListeningRemoteCommand.NextVerse,
        "previoustrack" to ListeningRemoteCommand.PreviousVerse,
    )

    // Why: the browser's seek offset is left out, so its buttons skip by the interval the episode player uses.
    private val skipCommands: Map<String, ListeningRemoteCommand> = mapOf(
        "seekforward" to ListeningRemoteCommand.SkipForward,
        "seekbackward" to ListeningRemoteCommand.SkipBackward,
    )
    private var isActive = false
    private var navigation: NowPlayingNavigationModel = NowPlayingNavigationModel.Tracks

    /*
     * Why: the position is republished every second, and a new metadata object makes the system redraw its controls;
     * the picture is compared by its cache key, so a renewed grant doesn't make the browser download it again.
     */
    private var shownMetadata: Triple<String, String, String?>? = null

    override fun requestActivation(): Boolean {
        if (isActive || !hasMediaSession()) return true
        isActive = true
        actionCommands.forEach { (action, command) ->
            setActionHandler(action) { commandChannel.trySend(command) }
        }
        applyNavigation()
        return true
    }

    override fun update(nowPlaying: NowPlayingModel) {
        if (!hasMediaSession()) return
        if (nowPlaying.navigation != navigation) {
            navigation = nowPlaying.navigation
            if (isActive) applyNavigation()
        }
        val artworkUrl = nowPlaying.artwork?.url
        val metadata = Triple(
            first = nowPlaying.chapterTitle,
            second = nowPlaying.subtitle,
            third = nowPlaying.artwork?.cacheKey,
        )
        if (metadata != shownMetadata) {
            shownMetadata = metadata
            // Why: a browser with the session but no metadata constructor still takes the buttons and the state.
            runCatching {
                mediaSession.metadata = createMetadata(
                    title = nowPlaying.chapterTitle,
                    artist = nowPlaying.subtitle,
                    artworkUrl = artworkUrl,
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
            (actionCommands.keys + skipCommands.keys).forEach { action ->
                setActionHandler(
                    action = action,
                    handler = null,
                )
            }
        }
        runCatching { mediaSession.setPositionState(null) }
        navigation = NowPlayingNavigationModel.Tracks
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

    // Why: an episode adds buttons that skip in time; a null handler hides them again for a chapter.
    private fun applyNavigation() {
        val isSkipping = navigation is NowPlayingNavigationModel.Skip
        skipCommands.forEach { (action, command) ->
            setActionHandler(
                action = action,
                handler = if (isSkipping) {
                    { commandChannel.trySend(command) }
                } else {
                    null
                },
            )
        }
    }

    private fun hasMediaSession(): Boolean = mediaSession != null

    private fun createMetadata(
        title: String,
        artist: String,
        artworkUrl: String?,
    ): dynamic {
        val init: dynamic = js("({})")
        init.title = title
        init.artist = artist
        if (artworkUrl != null) {
            val image: dynamic = js("({})")
            image.src = artworkUrl
            init.artwork = arrayOf(image)
        }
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
