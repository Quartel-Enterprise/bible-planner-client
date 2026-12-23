package com.quare.bibleplanner.core.chapterlistening.data.service

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionModeSpokenAudio
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskIdentifier
import platform.UIKit.UIBackgroundTaskInvalid

@OptIn(ExperimentalForeignApi::class)
internal class IosListeningMediaSession : ListeningMediaSession {
    private val nowPlayingControls = NowPlayingControls(createArtwork = ::createNowPlayingArtwork)
    override val commands: Flow<ListeningRemoteCommand> = nowPlayingControls.commands

    private val interruptionChannel = Channel<AudioInterruptionModel>(Channel.UNLIMITED)
    override val interruptions: Flow<AudioInterruptionModel> = interruptionChannel.receiveAsFlow()

    private val interruptionObserver = AudioSessionInterruptionObserver(
        onInterruption = { interruption -> interruptionChannel.trySend(interruption) },
    )
    private var isActive = false

    /*
     * Why: iOS suspends a background app once nothing plays, so while the next chapter is generated and
     * downloaded between chapters, with the screen locked, the session asks for time to finish loading it.
     */
    private var loadingTask: UIBackgroundTaskIdentifier = UIBackgroundTaskInvalid

    // Why: an interruption deactivates the session behind the app's back, so every start activates it again.
    override fun requestActivation(): Boolean {
        val audioSession = AVAudioSession.sharedInstance()
        audioSession.setCategory(
            category = AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeSpokenAudio,
            options = 0u,
            error = null,
        )
        if (!audioSession.setActive(true, error = null)) {
            Logger.w { "Could not activate the audio session for chapter listening" }
            return false
        }
        if (!isActive) {
            nowPlayingControls.registerCommands()
            interruptionObserver.start()
            isActive = true
        }
        return true
    }

    override fun update(nowPlaying: NowPlayingModel) {
        if (nowPlaying.isPlaying && !nowPlaying.isAudioLoaded) beginLoadingTask() else endLoadingTask()
        nowPlayingControls.update(nowPlaying)
    }

    override fun deactivate() {
        endLoadingTask()
        // Why: a picture still loading would otherwise republish an episode that never activated the session.
        nowPlayingControls.clear()
        if (!isActive) return
        isActive = false
        interruptionObserver.stop()
        AVAudioSession.sharedInstance().setActive(
            active = false,
            withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation,
            error = null,
        )
    }

    private fun beginLoadingTask() {
        if (loadingTask != UIBackgroundTaskInvalid) return
        loadingTask = UIApplication.sharedApplication.beginBackgroundTaskWithName(
            taskName = LOADING_TASK_NAME,
            expirationHandler = ::endLoadingTask,
        )
    }

    private fun endLoadingTask() {
        if (loadingTask == UIBackgroundTaskInvalid) return
        UIApplication.sharedApplication.endBackgroundTask(loadingTask)
        loadingTask = UIBackgroundTaskInvalid
    }

    private companion object {
        const val LOADING_TASK_NAME = "ChapterListeningLoading"
    }
}
