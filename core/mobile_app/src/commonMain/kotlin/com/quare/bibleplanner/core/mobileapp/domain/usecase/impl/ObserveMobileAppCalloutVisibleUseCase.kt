package com.quare.bibleplanner.core.mobileapp.domain.usecase.impl

import com.quare.bibleplanner.core.mobileapp.domain.repository.MobileAppCalloutRepository
import com.quare.bibleplanner.core.mobileapp.domain.usecase.ObserveMobileAppCalloutVisible
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.isMobile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class ObserveMobileAppCalloutVisibleUseCase(
    private val repository: MobileAppCalloutRepository,
    private val platform: Platform,
) : ObserveMobileAppCalloutVisible {
    // Why: a phone already runs the app the callout offers.
    override fun invoke(): Flow<Boolean> = if (platform.isMobile()) {
        flowOf(false)
    } else {
        repository.observeIsDismissed().map { isDismissed -> !isDismissed }
    }
}
