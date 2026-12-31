package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveSeriesCoverAnimationsEnabled
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart

internal class ObserveSeriesCoverAnimationsEnabledUseCase(
    private val observeCoversEnabled: ObserveCoversEnabled,
    private val observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
) : ObserveSeriesCoverAnimationsEnabled {
    /*
     * Why: it starts false, since the flag may wait seconds for the first fetch of the remote config and the episodes
     * must not. Failing to read either costs the movement, never the episodes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<Boolean> = observeCoversEnabled()
        .flatMapLatest { areCoversEnabled -> if (areCoversEnabled) observeCoverAnimationsEnabled() else flowOf(false) }
        .onStart { emit(false) }
        .catch { emit(false) }
        .distinctUntilChanged()
}
