package com.quare.bibleplanner.core.provider.billing.domain.repository

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Duration

/**
 * Answers each refresh with [answer], or, as the real repository does when the request fails, keeps the status it has
 * when [answer] is null. Records when each refresh was asked for.
 */
internal class FakeScriptedDesktopBillingRepository(
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val requestDuration: Duration = Duration.ZERO,
    var answer: SubscriptionStatus? = null,
) : DesktopBillingRepository {
    override val subscriptionStatus = MutableStateFlow<SubscriptionStatus?>(null)

    val refreshTimestamps = mutableListOf<Long>()

    override suspend fun refreshSubscriptionStatus(): SubscriptionStatus {
        refreshTimestamps += currentTimestampProvider.getCurrentTimestamp()
        delay(requestDuration)
        val status = answer ?: subscriptionStatus.value ?: SubscriptionStatus.Free
        subscriptionStatus.value = status
        return status
    }

    override fun clearSubscriptionStatus() {
        subscriptionStatus.value = null
    }

    override suspend fun getStorePackages(): List<StorePackage> = error("unused")

    override fun getCheckoutUrl(
        appUserId: String,
        packageIdentifier: String,
    ): String = error("unused")
}
