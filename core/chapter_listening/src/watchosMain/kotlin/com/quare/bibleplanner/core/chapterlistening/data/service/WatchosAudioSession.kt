package com.quare.bibleplanner.core.chapterlistening.data.service

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UnsafeNumber
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionActivationOptionNone
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionModeSpokenAudio
import platform.AVFAudio.AVAudioSessionRouteSharingPolicyLongFormAudio
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.activateWithOptions
import platform.AVFAudio.setActive
import kotlin.coroutines.resume

/*
 * Why: only long-form audio goes on playing with the wrist down, and watchOS activates it asynchronously: it takes the
 * headphones nearby or asks which ones to use, so having an output and having the session are one question here. The
 * player and the screens that wait for an output share this session, and it is given back once none of them needs it.
 * Main thread only.
 */
@OptIn(ExperimentalForeignApi::class)
class WatchosAudioSession {
    private val scope = MainScope()
    private val interruptionChannel = Channel<AudioInterruptionModel>(Channel.UNLIMITED)
    internal val interruptions: Flow<AudioInterruptionModel> = interruptionChannel.receiveAsFlow()
    private val interruptionObserver = AudioSessionInterruptionObserver(onInterruption = ::onInterruption)

    // Why: null until the system answers, so a screen doesn't ask for headphones that are about to be found.
    private val hasOutput = MutableStateFlow<Boolean?>(null)
    private var activation: Deferred<Boolean>? = null
    private var outputObserverCount = 0
    private var isHeldByPlayer = false

    // Why: apart from the output, since a call takes the session but leaves the headphones connected.
    internal var isActivated = false
        private set

    // Why: lost headphones ask for a new activation, but unlike a call they leave this session to be given back.
    private var hasSessionToGiveBack = false

    fun observeHasOutput(): Flow<Boolean> = flow {
        outputObserverCount++
        try {
            if (hasOutput.value != true) requestActivation()
            emitAll(hasOutput.filterNotNull())
        } finally {
            outputObserverCount--
            releaseIfUnused()
        }
    }.flowOn(Dispatchers.Main.immediate)

    // Why: whoever asks while the system's list of headphones is open waits for the same answer.
    suspend fun requestActivation(): Boolean {
        if (isActivated) return true
        val current = activation?.takeIf { it.isActive } ?: scope.async { requestLongFormActivation() }
        activation = current
        return current.await()
    }

    internal fun hold() {
        isHeldByPlayer = true
    }

    internal fun release() {
        isHeldByPlayer = false
        releaseIfUnused()
    }

    @OptIn(UnsafeNumber::class)
    private suspend fun requestLongFormActivation(): Boolean {
        val audioSession = AVAudioSession.sharedInstance()
        audioSession.setCategory(
            category = AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeSpokenAudio,
            routeSharingPolicy = AVAudioSessionRouteSharingPolicyLongFormAudio,
            options = 0u,
            error = null,
        )
        isActivated = suspendCancellableCoroutine { continuation ->
            audioSession.activateWithOptions(AVAudioSessionActivationOptionNone) { isActivated, error ->
                if (!isActivated) Logger.w { "Could not activate the watch's audio session: ${error?.code}" }
                continuation.resume(isActivated)
            }
        }
        if (isActivated) {
            hasSessionToGiveBack = true
            interruptionObserver.start()
        }
        // Why: after a call the output still counts as there, and a failed activation is what tells it is gone.
        hasOutput.value = isActivated
        releaseIfUnused()
        return isActivated
    }

    private fun onInterruption(interruption: AudioInterruptionModel) {
        when (interruption) {
            AudioInterruptionModel.BEGAN -> {
                isActivated = false
                hasSessionToGiveBack = false
            }

            AudioInterruptionModel.PAUSE_REQUESTED -> {
                isActivated = false
                hasOutput.value = false
            }

            AudioInterruptionModel.ENDED -> Unit
        }
        interruptionChannel.trySend(interruption)
    }

    @OptIn(UnsafeNumber::class)
    private fun releaseIfUnused() {
        if (isHeldByPlayer || outputObserverCount > 0) return
        hasOutput.value = null
        interruptionObserver.stop()
        isActivated = false
        if (!hasSessionToGiveBack) return
        hasSessionToGiveBack = false
        AVAudioSession.sharedInstance().setActive(
            active = false,
            withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation,
            error = null,
        )
    }
}
