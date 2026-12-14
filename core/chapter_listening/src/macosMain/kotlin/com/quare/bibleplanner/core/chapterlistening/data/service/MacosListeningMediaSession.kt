package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import platform.AppKit.NSBitmapImageRep
import platform.AppKit.NSImage
import platform.Foundation.NSData
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingPlaybackStatePaused
import platform.MediaPlayer.MPNowPlayingPlaybackStatePlaying
import platform.MediaPlayer.MPNowPlayingPlaybackStateStopped
import objcnames.classes.NSImage as ArtworkImage

/*
 * Why: macOS has no audio session to activate or lose, and a Mac app keeps running in the background, so only the
 * Now Playing controls are left: the menu bar's Now Playing and the media keys, which the Mac shows from the playback
 * state the app sets, not from the playback rate alone as iOS does.
 */
internal class MacosListeningMediaSession : ListeningMediaSession {
    private val nowPlayingControls = NowPlayingControls(createArtwork = ::createArtwork)
    override val commands: Flow<ListeningRemoteCommand> = nowPlayingControls.commands
    override val interruptions: Flow<AudioInterruptionModel> = emptyFlow()

    private var isActive = false

    override fun requestActivation(): Boolean {
        if (!isActive) {
            nowPlayingControls.registerCommands()
            isActive = true
        }
        return true
    }

    override fun update(nowPlaying: NowPlayingModel) {
        nowPlayingControls.update(nowPlaying)
        MPNowPlayingInfoCenter.defaultCenter().playbackState = if (nowPlaying.isPlaying) {
            MPNowPlayingPlaybackStatePlaying
        } else {
            MPNowPlayingPlaybackStatePaused
        }
    }

    // Why: a chapter that never played has still published its Now Playing, which the Mac shows until cleared.
    override fun deactivate() {
        isActive = false
        nowPlayingControls.clear()
        MPNowPlayingInfoCenter.defaultCenter().playbackState = MPNowPlayingPlaybackStateStopped
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun createArtwork(data: NSData): MPMediaItemArtwork? {
        // Why: NSImage(data) throws for bytes that aren't a picture, where the bitmap reader returns null.
        val bitmap = NSBitmapImageRep.imageRepWithData(data) ?: return null
        val image = NSImage(size = bitmap.size).apply { addRepresentation(bitmap) }
        // Why: MediaPlayer only forward-declares NSImage, so AppKit's image is handed over as that declaration.
        val artworkImage = image as ArtworkImage
        return MPMediaItemArtwork(
            boundsSize = image.size,
            requestHandler = { _ -> artworkImage },
        )
    }
}
