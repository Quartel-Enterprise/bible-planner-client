package com.quare.bibleplanner.watch.audio

import com.quare.bibleplanner.core.chapterlistening.data.service.WatchosAudioSession
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionPortBuiltInSpeaker
import platform.AVFAudio.AVAudioSessionPortDescription
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.currentRoute
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue

/*
 * Why: an app can't open the Bluetooth settings of watchOS. Activating the session is what asks for the headphones, in
 * the system's own list, which also has the speaker on the watches that can play on it: hence no speaker button here.
 */
internal class WatchosAudioOutput(
    private val audioSession: WatchosAudioSession,
) : WatchAudioOutput {
    private val scope = MainScope()

    override val isSpeakerOffered: Boolean = false

    override fun observeIsReady(): Flow<Boolean> = audioSession.observeHasOutput()

    override fun observeDevice(): Flow<WatchAudioDeviceModel?> = callbackFlow {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVAudioSessionRouteChangeNotification,
            `object` = AVAudioSession.sharedInstance(),
            queue = NSOperationQueue.mainQueue,
        ) { _ -> trySend(findDeviceOrNull()) }
        trySend(findDeviceOrNull())
        awaitClose { NSNotificationCenter.defaultCenter.removeObserver(observer) }
    }.distinctUntilChanged()

    override fun openHeadphoneSettings() {
        scope.launch { audioSession.requestActivation() }
    }

    override fun openSpeakerPicker() {
        // Why: never asked, since isSpeakerOffered is false.
    }

    override fun openOutputPicker() {
        // Why: watchOS gives an app no list of outputs once it has one, so the screen opens the system's player instead.
    }

    private fun findDeviceOrNull(): WatchAudioDeviceModel? = (
        AVAudioSession
            .sharedInstance()
            .currentRoute.outputs
            .firstOrNull() as? AVAudioSessionPortDescription
    )?.let { port ->
        WatchAudioDeviceModel(
            name = port.portName,
            isWatchSpeaker = port.portType == AVAudioSessionPortBuiltInSpeaker,
        )
    }
}
