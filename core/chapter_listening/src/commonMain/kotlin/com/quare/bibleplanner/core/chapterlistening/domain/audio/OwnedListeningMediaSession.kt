package com.quare.bibleplanner.core.chapterlistening.domain.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.coroutines.flow.Flow

// Why: an owner's view of the system media session; activating it takes the focus from the other owner.
internal class OwnedListeningMediaSession(
    private val owner: ListeningAudioOwner,
    private val focus: ListeningAudioFocus,
) : ListeningMediaSession {
    override val commands: Flow<ListeningRemoteCommand> = focus.observeCommands(owner)
    override val interruptions: Flow<AudioInterruptionModel> = focus.observeInterruptions(owner)

    override fun requestActivation(): Boolean = focus.requestActivation(owner)

    override fun update(nowPlaying: NowPlayingModel) {
        focus.update(
            owner = owner,
            nowPlaying = nowPlaying,
        )
    }

    override fun deactivate() {
        focus.deactivate(owner)
    }
}
