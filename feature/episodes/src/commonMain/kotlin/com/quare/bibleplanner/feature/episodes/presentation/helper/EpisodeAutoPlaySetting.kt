package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeAutoPlayEnabled
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeAutoPlayEnabled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach

/*
 * Why: the saved choice is the source of truth, and nothing reads autoplay before it arrives, so a countdown never
 * starts on the default while autoplay is saved off. The person's last flip shows at once and stays on top of the
 * saved value until the save brings that same value back, so a read still in flight can't flip the switch back.
 */
internal class EpisodeAutoPlaySetting(
    private val observeEpisodeAutoPlayEnabled: ObserveEpisodeAutoPlayEnabled,
    private val setEpisodeAutoPlayEnabled: SetEpisodeAutoPlayEnabled,
) {
    private val chosen = MutableStateFlow<Boolean?>(null)

    fun observe(): Flow<Boolean> = combine(
        observeEpisodeAutoPlayEnabled().onEach { saved -> chosen.compareAndSet(saved, null) },
        chosen,
    ) { saved, latestChosen -> latestChosen ?: saved }.distinctUntilChanged()

    suspend fun set(isEnabled: Boolean) {
        chosen.value = isEnabled
        setEpisodeAutoPlayEnabled(isEnabled)
    }
}
