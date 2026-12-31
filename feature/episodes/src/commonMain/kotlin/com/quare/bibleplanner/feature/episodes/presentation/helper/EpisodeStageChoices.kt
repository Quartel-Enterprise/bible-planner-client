package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeStageChoicesModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/*
 * Why: a player screen ends when it is minimized, while its episode plays on, so the next one takes the choices from
 * here. Bound as a single; they last until they are changed or the app closes.
 */
internal class EpisodeStageChoices {
    val state: StateFlow<EpisodeStageChoicesModel>
        field = MutableStateFlow(
            EpisodeStageChoicesModel(
                isAudioOnly = false,
                isSubtitlesEnabled = true,
                isSpeakerNameShown = false,
            ),
        )

    fun setAudioOnly(isEnabled: Boolean) {
        state.update { choices -> choices.copy(isAudioOnly = isEnabled) }
    }

    fun setSubtitles(isEnabled: Boolean) {
        state.update { choices -> choices.copy(isSubtitlesEnabled = isEnabled) }
    }

    fun setSpeakerName(isEnabled: Boolean) {
        state.update { choices -> choices.copy(isSpeakerNameShown = isEnabled) }
    }
}
