package com.quare.bibleplanner.feature.episodes.presentation.helper

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * Why: a player screen ends when it is minimized, while its episode plays on, so the next one takes the choice from
 * here. Bound as a single; it lasts until it is turned off or the app closes.
 */
internal class EpisodeAudioOnlyChoice {
    val isEnabled: StateFlow<Boolean>
        field = MutableStateFlow(false)

    fun set(isEnabled: Boolean) {
        this.isEnabled.value = isEnabled
    }
}
