package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveBooleanRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

internal class ObserveCoversEnabledUseCase(
    private val observeBooleanRemoteConfig: ObserveBooleanRemoteConfig,
) : ObserveCoversEnabled {
    override fun invoke(): Flow<Boolean> = observeBooleanRemoteConfig(
        key = BOOK_COVERS_ENABLED_KEY,
        default = false,
    ).distinctUntilChanged()

    private companion object {
        const val BOOK_COVERS_ENABLED_KEY = "book_covers_enabled"
    }
}
