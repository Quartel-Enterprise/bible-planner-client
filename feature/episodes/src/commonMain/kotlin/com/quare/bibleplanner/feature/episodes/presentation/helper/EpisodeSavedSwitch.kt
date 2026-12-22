package com.quare.bibleplanner.feature.episodes.presentation.helper

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach

/*
 * Why: a switch of the player whose saved choice is the source of truth. The person's last flip shows at once and
 * stays on top of the saved value until the save brings that same value back, so a read still in flight can't flip the
 * switch back.
 */
internal class EpisodeSavedSwitch(
    private val observeSaved: () -> Flow<Boolean>,
    private val save: suspend (Boolean) -> Unit,
) {
    private val chosen = MutableStateFlow<Boolean?>(null)

    fun observe(): Flow<Boolean> = combine(
        observeSaved().onEach { saved -> chosen.compareAndSet(saved, null) },
        chosen,
    ) { saved, latestChosen -> latestChosen ?: saved }.distinctUntilChanged()

    suspend fun set(isEnabled: Boolean) {
        chosen.value = isEnabled
        save(isEnabled)
    }
}
