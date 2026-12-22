package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeAutoPlayEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeTheaterModeEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeAutoPlayEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeTheaterModeEnabled
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSavedSwitchUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/*
 * Why: autoplay and the theater mode, the device's saved choices. The local state waits for both, so a countdown never
 * starts on the default while autoplay is saved off, and the page never opens in one layout to jump to the other.
 */
internal class EpisodePlayerSavedSettings(
    observeEpisodeAutoPlayEnabled: ObserveEpisodeAutoPlayEnabled,
    setEpisodeAutoPlayEnabled: SetEpisodeAutoPlayEnabled,
    observeEpisodeTheaterModeEnabled: ObserveEpisodeTheaterModeEnabled,
    setEpisodeTheaterModeEnabled: SetEpisodeTheaterModeEnabled,
) {
    private val autoPlay = EpisodeSavedSwitch(
        observeSaved = observeEpisodeAutoPlayEnabled::invoke,
        save = setEpisodeAutoPlayEnabled::invoke,
    )
    private val theaterMode = EpisodeSavedSwitch(
        observeSaved = observeEpisodeTheaterModeEnabled::invoke,
        save = setEpisodeTheaterModeEnabled::invoke,
    )

    fun applyTo(local: Flow<EpisodePlayerLocalStateModel>): Flow<EpisodePlayerLocalStateModel> = combine(
        local,
        autoPlay.observe(),
        theaterMode.observe(),
    ) { latestLocal, isAutoPlayEnabled, isTheaterModeEnabled ->
        latestLocal.copy(
            isAutoPlayNextEnabled = isAutoPlayEnabled,
            isTheaterModeEnabled = isTheaterModeEnabled,
        )
    }

    suspend fun set(event: EpisodePlayerSavedSwitchUiEvent) {
        val switch = when (event) {
            is EpisodePlayerUiEvent.OnAutoPlayNextToggle -> autoPlay
            is EpisodePlayerUiEvent.OnTheaterModeToggle -> theaterMode
        }
        switch.set(event.isEnabled)
    }
}
