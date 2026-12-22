package com.quare.bibleplanner.core.mobileapp.domain.usecase.impl

import com.quare.bibleplanner.core.mobileapp.domain.repository.MobileAppCalloutRepository
import com.quare.bibleplanner.core.mobileapp.domain.usecase.DismissMobileAppCallout

internal class DismissMobileAppCalloutUseCase(
    private val repository: MobileAppCalloutRepository,
) : DismissMobileAppCallout {
    override suspend fun invoke() {
        repository.dismiss()
    }
}
