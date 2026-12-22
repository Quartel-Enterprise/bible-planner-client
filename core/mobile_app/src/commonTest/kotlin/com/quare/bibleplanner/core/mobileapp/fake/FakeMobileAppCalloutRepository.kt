package com.quare.bibleplanner.core.mobileapp.fake

import com.quare.bibleplanner.core.mobileapp.domain.repository.MobileAppCalloutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeMobileAppCalloutRepository(
    isDismissed: Boolean,
) : MobileAppCalloutRepository {
    val isDismissed = MutableStateFlow(isDismissed)
    var dismissCalls = 0

    override fun observeIsDismissed(): Flow<Boolean> = isDismissed

    override suspend fun dismiss() {
        dismissCalls++
        isDismissed.value = true
    }
}
