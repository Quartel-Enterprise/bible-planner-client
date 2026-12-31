package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveSeriesCoverAnimationsEnabled
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart

internal class ObserveSeriesCoverAnimationsEnabledUseCase(
    private val observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
) : ObserveSeriesCoverAnimationsEnabled {
    // Why: it starts false, so the episodes don't wait for the setting.
    override fun invoke(): Flow<Boolean> = observeCoverAnimationsEnabled()
        .toFalseOnFailure()
        .onStart { emit(false) }
        .distinctUntilChanged()

    // Why: failing to read it costs the movement, never the episodes.
    private fun Flow<Boolean>.toFalseOnFailure(): Flow<Boolean> = catch { error ->
        Logger.w(error) { "Whether the series' covers may move can't be read" }
        emit(false)
    }
}
