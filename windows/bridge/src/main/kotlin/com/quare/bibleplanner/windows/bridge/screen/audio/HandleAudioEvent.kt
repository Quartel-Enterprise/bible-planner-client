package com.quare.bibleplanner.windows.bridge.screen.audio

internal class HandleAudioEvent(
    private val player: WindowsAudioPlayer,
    private val mediaSession: WindowsMediaSession,
) {
    operator fun invoke(event: AudioEvent) {
        when (event) {
            is AudioEvent.Position -> player.onPosition(event)
            is AudioEvent.Ended -> player.onEnded(event)
            is AudioEvent.Failed -> player.onFailed(event)
            is AudioEvent.Press -> mediaSession.onPress(event.button)
        }
    }
}
