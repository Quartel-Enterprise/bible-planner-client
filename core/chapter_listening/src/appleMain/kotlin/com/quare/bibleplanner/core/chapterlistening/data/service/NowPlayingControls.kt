package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import kotlinx.cinterop.UnsafeNumber
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import platform.Foundation.NSData
import platform.Foundation.NSNumber
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import kotlin.time.DurationUnit

/*
 * Why: iOS's lock screen and Control Center, the watch's Now Playing and the Mac's, with its media keys, read the same
 * system info and send the same remote commands, so every listening session publishes the chapter through this one.
 */
internal class NowPlayingControls(
    createArtwork: (NSData) -> MPMediaItemArtwork?,
) {
    private val commandChannel = Channel<ListeningRemoteCommand>(Channel.UNLIMITED)
    val commands: Flow<ListeningRemoteCommand> = commandChannel.receiveAsFlow()

    private val commandTargets = mutableListOf<Pair<MPRemoteCommand, Any>>()
    private var isPlaying = false
    private var shownNowPlaying: NowPlayingModel? = null
    private var appliedNavigation: NowPlayingNavigationModel? = null
    private val artworkLoader = NowPlayingArtworkLoader(
        createArtwork = createArtwork,
        onLoaded = ::onArtworkLoaded,
    )

    fun registerCommands() {
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        addTarget(center.playCommand) { ListeningRemoteCommand.Play }
        addTarget(center.pauseCommand) { ListeningRemoteCommand.Pause }
        addTarget(center.togglePlayPauseCommand) {
            if (isPlaying) ListeningRemoteCommand.Pause else ListeningRemoteCommand.Play
        }
        addTarget(center.nextTrackCommand) { ListeningRemoteCommand.NextVerse }
        addTarget(center.previousTrackCommand) { ListeningRemoteCommand.PreviousVerse }
        addTarget(center.skipForwardCommand) { ListeningRemoteCommand.SkipForward }
        addTarget(center.skipBackwardCommand) { ListeningRemoteCommand.SkipBackward }
        appliedNavigation = null
        applyNavigation(shownNowPlaying?.navigation ?: NowPlayingNavigationModel.Tracks)
    }

    fun update(nowPlaying: NowPlayingModel) {
        isPlaying = nowPlaying.isPlaying
        shownNowPlaying = nowPlaying
        applyNavigation(nowPlaying.navigation)
        publish(nowPlaying)
    }

    fun clear() {
        commandTargets.forEach { (command, target) ->
            command.removeTarget(target)
            command.enabled = false
        }
        commandTargets.clear()
        shownNowPlaying = null
        appliedNavigation = null
        artworkLoader.reset()
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
    }

    /*
     * Why: republishing a playing item's last elapsed time would move the system's clock back; it is republished each
     * second anyway, and takes the picture with it then. Only one whose time stands still is republished now.
     */
    private fun onArtworkLoaded() {
        val current = shownNowPlaying ?: return
        if (!current.isSystemTimeMoving()) publish(current)
    }

    private fun publish(nowPlaying: NowPlayingModel) {
        val artwork = artworkLoader.artworkFor(nowPlaying.artwork)
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = buildMap<Any?, Any?> {
            this[MPMediaItemPropertyTitle] = nowPlaying.verseNumber?.let { number ->
                "${nowPlaying.chapterTitle}:$number"
            } ?: nowPlaying.chapterTitle
            this[MPMediaItemPropertyArtist] = nowPlaying.subtitle
            this[MPMediaItemPropertyAlbumTitle] = nowPlaying.chapterTitle
            this[MPMediaItemPropertyPlaybackDuration] = NSNumber(nowPlaying.time.total.toDouble(DurationUnit.SECONDS))
            this[MPNowPlayingInfoPropertyElapsedPlaybackTime] =
                NSNumber(nowPlaying.time.elapsed.toDouble(DurationUnit.SECONDS))
            // Why: while the chapter loads nothing plays, so the system must not move its time forward.
            this[MPNowPlayingInfoPropertyPlaybackRate] = NSNumber(if (nowPlaying.isSystemTimeMoving()) 1.0 else 0.0)
            if (artwork != null) this[MPMediaItemPropertyArtwork] = artwork
        }
    }

    // Why: the system shows next and previous for a chapter's verses, and the skip buttons for an episode instead.
    private fun applyNavigation(navigation: NowPlayingNavigationModel) {
        if (commandTargets.isEmpty() || navigation == appliedNavigation) return
        appliedNavigation = navigation
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        val isSkipping = navigation is NowPlayingNavigationModel.Skip
        center.nextTrackCommand.enabled = !isSkipping
        center.previousTrackCommand.enabled = !isSkipping
        center.skipForwardCommand.enabled = isSkipping
        center.skipBackwardCommand.enabled = isSkipping
        if (navigation is NowPlayingNavigationModel.Skip) {
            val intervals = listOf(NSNumber(navigation.interval.toDouble(DurationUnit.SECONDS)))
            center.skipForwardCommand.preferredIntervals = intervals
            center.skipBackwardCommand.preferredIntervals = intervals
        }
    }

    private fun NowPlayingModel.isSystemTimeMoving(): Boolean = isPlaying && isAudioLoaded

    @OptIn(UnsafeNumber::class)
    private fun addTarget(
        command: MPRemoteCommand,
        createCommand: () -> ListeningRemoteCommand,
    ) {
        command.enabled = true
        val target = command.addTargetWithHandler { _ ->
            commandChannel.trySend(createCommand())
            MPRemoteCommandHandlerStatusSuccess
        }
        commandTargets += command to target
    }
}
