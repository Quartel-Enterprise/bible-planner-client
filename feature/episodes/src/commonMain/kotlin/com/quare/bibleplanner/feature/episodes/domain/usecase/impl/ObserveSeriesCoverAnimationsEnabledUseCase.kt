package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import co.touchlab.kermit.Logger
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
     * must not.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<Boolean> = observeCoversEnabled()
        .toFalseOnFailure()
        .flatMapLatest { areCoversEnabled ->
            if (areCoversEnabled) observeCoverAnimationsEnabled().toFalseOnFailure() else flowOf(false)
        }.onStart { emit(false) }
        .distinctUntilChanged()

    // Why: failing to read either costs the movement, never the episodes. Each is caught alone, so the other goes on.
    private fun Flow<Boolean>.toFalseOnFailure(): Flow<Boolean> = catch { error ->
        Logger.w(error) { "Whether the series' covers may move can't be read" }
        emit(false)
    }
}
