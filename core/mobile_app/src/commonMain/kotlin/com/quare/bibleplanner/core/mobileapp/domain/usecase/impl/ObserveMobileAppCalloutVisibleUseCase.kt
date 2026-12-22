package com.quare.bibleplanner.core.mobileapp.domain.usecase.impl

import com.quare.bibleplanner.core.mobileapp.domain.repository.MobileAppCalloutRepository
import com.quare.bibleplanner.core.mobileapp.domain.usecase.ObserveMobileAppCalloutVisible
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.offersMobileApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class ObserveMobileAppCalloutVisibleUseCase(
    private val repository: MobileAppCalloutRepository,
    private val platform: Platform,
) : ObserveMobileAppCalloutVisible {
    override fun invoke(): Flow<Boolean> = if (platform.offersMobileApp()) {
        repository.observeIsDismissed().map { isDismissed -> !isDismissed }
    } else {
        flowOf(false)
    }
}
