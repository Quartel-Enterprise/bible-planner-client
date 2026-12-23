package com.quare.bibleplanner.watch.audio

import com.quare.bibleplanner.core.chapterlistening.data.service.WatchosAudioSession
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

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

    override fun openHeadphoneSettings() {
        scope.launch { audioSession.requestActivation() }
    }

    override fun openSpeakerPicker() {
        // Why: never asked, since isSpeakerOffered is false.
    }
}
