package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class WatchosListeningMediaSession(
    private val audioSession: WatchosAudioSession,
) : ListeningMediaSession {
    private val silenceBeforeAudio: Duration = 5.seconds
    private val scope = MainScope()
    private val nowPlayingControls = NowPlayingControls(createArtwork = ::createNowPlayingArtwork)
    private val delayedStartChannel = Channel<ListeningRemoteCommand>(Channel.CONFLATED)
    override val commands: Flow<ListeningRemoteCommand> = merge(
        nowPlayingControls.commands,
        delayedStartChannel.receiveAsFlow(),
    )
    override val interruptions: Flow<AudioInterruptionModel> = audioSession.interruptions

    private var delayedStartJob: Job? = null
    private var loadingActivity: ExpiringActivity? = null
    private var endLoadingJob: Job? = null
    private var hasRegisteredCommands = false

    /*
     * Why: the player asks for an answer at once, and watchOS only gives one later. The screens wait for the output
     * before they start, so the session is usually active by now; after a call or lost headphones it isn't, and the
     * player stays paused until the system answers, then is told to play as if by the play button.
     */
    override fun requestActivation(): Boolean {
        audioSession.hold()
        if (!hasRegisteredCommands) {
            nowPlayingControls.registerCommands()
            hasRegisteredCommands = true
        }
        if (audioSession.isActivated) return true
        delayedStartJob?.cancel()
        delayedStartJob = scope.launch {
            if (audioSession.requestActivation()) delayedStartChannel.trySend(ListeningRemoteCommand.Play)
        }
        return false
    }

    override fun update(nowPlaying: NowPlayingModel) {
        // Why: a chapter still loading hasn't asked for the session yet, and its screen may close meanwhile.
        if (nowPlaying.isPlaying) audioSession.hold()
        when {
            !nowPlaying.isPlaying -> endLoadingActivity()
            nowPlaying.isAudioLoaded -> endLoadingActivityOnceHeard()
            else -> beginLoadingActivity()
        }
        nowPlayingControls.update(nowPlaying)
    }

    override fun deactivate() {
        delayedStartJob?.cancel()
        endLoadingActivity()
        nowPlayingControls.clear()
        hasRegisteredCommands = false
        audioSession.release()
    }

    // Why: watchOS suspends the app once nothing plays, and the next chapter may still be loading with the wrist down.
    private fun beginLoadingActivity() {
        endLoadingJob?.cancel()
        if (loadingActivity?.hasExpired != false) loadingActivity = ExpiringActivity(LOADING_ACTIVITY_NAME)
    }

    // Why: a loaded chapter still waits a moment in silence before its first verse, with nothing playing.
    private fun endLoadingActivityOnceHeard() {
        if (loadingActivity == null || endLoadingJob?.isActive == true) return
        endLoadingJob = scope.launch {
            delay(silenceBeforeAudio)
            endLoadingActivity()
        }
    }

    private fun endLoadingActivity() {
        endLoadingJob?.cancel()
        loadingActivity?.end()
        loadingActivity = null
    }

    private companion object {
        const val LOADING_ACTIVITY_NAME = "ChapterListeningLoading"
    }
}
