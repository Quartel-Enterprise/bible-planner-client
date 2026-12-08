package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveIsEpisodesEnabled
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveBooleanRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

// Why: the rollout starts behind this flag, off by default, so the tab and the book section ship hidden.
internal class ObserveIsEpisodesEnabledUseCase(
    private val observeBooleanRemoteConfig: ObserveBooleanRemoteConfig,
) : ObserveIsEpisodesEnabled {
    override fun invoke(): Flow<Boolean> = observeBooleanRemoteConfig(
        key = EPISODES_ENABLED_KEY,
        default = false,
    ).distinctUntilChanged()

    private companion object {
        const val EPISODES_ENABLED_KEY = "episodes_enabled"
    }
}
