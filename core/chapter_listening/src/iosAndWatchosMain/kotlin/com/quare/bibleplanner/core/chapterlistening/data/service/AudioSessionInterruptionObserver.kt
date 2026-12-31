package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import kotlinx.cinterop.UnsafeNumber
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionOptionKey
import platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeEnded
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.darwin.NSObjectProtocol

// Why: the iPhone and the watch report a call or lost headphones alike; only activating the session differs.
internal class AudioSessionInterruptionObserver(
    private val onInterruption: (AudioInterruptionModel) -> Unit,
) {
    private val observers = mutableListOf<NSObjectProtocol>()

    fun start() {
        if (observers.isNotEmpty()) return
        observe(
            name = AVAudioSessionInterruptionNotification,
            onNotification = ::onInterruptionNotification,
        )
        observe(
            name = AVAudioSessionRouteChangeNotification,
            onNotification = ::onRouteChange,
        )
    }

    fun stop() {
        observers.forEach(NSNotificationCenter.defaultCenter::removeObserver)
        observers.clear()
    }

    private fun observe(
        name: String?,
        onNotification: (NSNotification?) -> Unit,
    ) {
        observers += NSNotificationCenter.defaultCenter.addObserverForName(
            name = name,
            `object` = AVAudioSession.sharedInstance(),
            queue = NSOperationQueue.mainQueue,
            usingBlock = onNotification,
        )
    }

    @OptIn(UnsafeNumber::class)
    private fun onInterruptionNotification(notification: NSNotification?) {
        val type = notification.readNumber(AVAudioSessionInterruptionTypeKey)
        val options = notification.readNumber(AVAudioSessionInterruptionOptionKey) ?: 0uL
        val shouldResume = options and AVAudioSessionInterruptionOptionShouldResume.toULong() != 0uL
        when {
            type == AVAudioSessionInterruptionTypeBegan.toULong() -> onInterruption(AudioInterruptionModel.BEGAN)

            type == AVAudioSessionInterruptionTypeEnded.toULong() && shouldResume ->
                onInterruption(AudioInterruptionModel.ENDED)
        }
    }

    // Why: unplugging headphones or losing Bluetooth must pause instead of reading out loud.
    @OptIn(UnsafeNumber::class)
    private fun onRouteChange(notification: NSNotification?) {
        val reason = notification.readNumber(AVAudioSessionRouteChangeReasonKey)
        if (reason == AVAudioSessionRouteChangeReasonOldDeviceUnavailable.toULong()) {
            onInterruption(AudioInterruptionModel.PAUSE_REQUESTED)
        }
    }

    // Why: NSUInteger is 32 bits on arm64_32 watches, so the values are only compared as 64.
    private fun NSNotification?.readNumber(key: String?): ULong? =
        (this?.userInfo?.get(key) as? NSNumber)?.unsignedLongLongValue
}
