package com.quare.bibleplanner.windows.bridge.screen.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow

/*
 * Why: the chapter or the episode in Windows' media controls, whose buttons and the keyboard's come back as commands.
 * The speakers are shared with every other app, so there is no audio focus to ask for or lose.
 */
internal class WindowsMediaSession(
    private val queue: AudioCommandQueue,
) : ListeningMediaSession {
    private val commandChannel = Channel<ListeningRemoteCommand>(Channel.UNLIMITED)
    override val commands: Flow<ListeningRemoteCommand> = commandChannel.receiveAsFlow()
    override val interruptions: Flow<AudioInterruptionModel> = emptyFlow()

    override fun requestActivation(): Boolean = true

    override fun update(nowPlaying: NowPlayingModel) {
        queue.send(
            AudioCommand.Show(
                title = nowPlaying.chapterTitle,
                subtitle = nowPlaying.subtitle,
                artworkUrl = nowPlaying.artwork?.url,
                artworkKey = nowPlaying.artwork?.cacheKey,
                canSkip = nowPlaying.navigation is NowPlayingNavigationModel.Skip,
                elapsed = nowPlaying.time.elapsed.inWholeMilliseconds,
                total = nowPlaying.time.total.inWholeMilliseconds,
                isLoaded = nowPlaying.isAudioLoaded,
                isPlaying = nowPlaying.isPlaying,
            ),
        )
    }

    override fun deactivate() {
        queue.send(AudioCommand.Hide)
    }

    fun onPress(button: MediaButton) {
        commandChannel.trySend(
            when (button) {
                MediaButton.Play -> ListeningRemoteCommand.Play
                MediaButton.Pause -> ListeningRemoteCommand.Pause
                MediaButton.Stop -> ListeningRemoteCommand.Stop
                MediaButton.Next -> ListeningRemoteCommand.NextVerse
                MediaButton.Previous -> ListeningRemoteCommand.PreviousVerse
                MediaButton.FastForward -> ListeningRemoteCommand.SkipForward
                MediaButton.Rewind -> ListeningRemoteCommand.SkipBackward
            },
        )
    }
}
