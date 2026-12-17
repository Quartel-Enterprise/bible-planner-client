package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveBooleanRemoteConfig
import kotlinx.coroutines.flow.Flow

// Why: the store apps (Android, iOS, the Mac) hide the Instagram link when remote config turns it off.
internal class ObserveInstagramLinkVisibleFromRemoteConfigUseCase(
    private val observeBooleanRemoteConfig: ObserveBooleanRemoteConfig,
) : ObserveInstagramLinkVisible {
    override fun invoke(): Flow<Boolean> = observeBooleanRemoteConfig("show_instagram")
}
