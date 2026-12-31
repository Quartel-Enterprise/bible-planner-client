package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeAutoPlayEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeTheaterModeEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeAutoPlayEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeTheaterModeEnabled
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSavedSwitchUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSavedUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/*
 * Why: autoplay, the theater mode and the player's keys, the device's saved choices. The local state waits for them, so
 * a countdown never starts on the default while autoplay is saved off, and the page never opens in one layout to jump
 * to the other. Audio only is kept with them, though only while the app runs.
 */
internal class EpisodePlayerSavedSettings(
    private val shortcutEditor: EpisodePlayerShortcutEditor,
    private val audioOnlyChoice: EpisodeAudioOnlyChoice,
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
        applyAudioOnlyTo(local),
        autoPlay.observe(),
        theaterMode.observe(),
        shortcutEditor.observeShortcuts(),
        shortcutEditor.edit,
    ) { latestLocal, isAutoPlayEnabled, isTheaterModeEnabled, shortcuts, shortcutEdit ->
        // Why: a key being changed is forgotten with the list it is changed in, however and whenever the list closes.
        val isListOpen = latestLocal.openSheet == EpisodePlayerSheet.SHORTCUTS
        if (!isListOpen) shortcutEditor.close()
        latestLocal.copy(
            isAutoPlayNextEnabled = isAutoPlayEnabled,
            isTheaterModeEnabled = isTheaterModeEnabled,
            shortcuts = shortcuts,
            shortcutEdit = shortcutEdit.takeIf { isListOpen },
        )
    }

    private fun applyAudioOnlyTo(local: Flow<EpisodePlayerLocalStateModel>): Flow<EpisodePlayerLocalStateModel> =
        combine(
            local,
            audioOnlyChoice.isEnabled,
        ) { latestLocal, isAudioOnly -> latestLocal.copy(isAudioOnly = isAudioOnly) }

    suspend fun onEvent(event: EpisodePlayerSavedUiEvent) {
        when (event) {
            is EpisodePlayerSavedSwitchUiEvent -> set(event)
            is EpisodePlayerShortcutEditUiEvent -> shortcutEditor.onEvent(event)
        }
    }

    private suspend fun set(event: EpisodePlayerSavedSwitchUiEvent) {
        when (event) {
            is EpisodePlayerUiEvent.OnAudioOnlyToggle -> audioOnlyChoice.set(event.isEnabled)
            is EpisodePlayerUiEvent.OnAutoPlayNextToggle -> autoPlay.set(event.isEnabled)
            is EpisodePlayerUiEvent.OnTheaterModeToggle -> theaterMode.set(event.isEnabled)
        }
    }
}
