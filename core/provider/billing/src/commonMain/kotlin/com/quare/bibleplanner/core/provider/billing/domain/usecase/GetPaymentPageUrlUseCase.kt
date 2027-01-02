package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.buildPlaySubscriptionUrl

internal class GetPaymentPageUrlUseCase(
    private val appSubscriptionCatalog: AppSubscriptionCatalog,
) : GetPaymentPageUrl {
    override fun invoke(status: SubscriptionStatus): String? = when (status) {
        SubscriptionStatus.Free -> null

        is SubscriptionStatus.Pro -> getUrl(
            store = status.store,
            productIdentifier = status.productIdentifier,
            managementUrl = status.managementUrl,
        )

        is SubscriptionStatus.EndedByFailedPayment -> getUrl(
            store = status.store,
            productIdentifier = status.productIdentifier,
            managementUrl = status.managementUrl,
        )
    }

    private fun getUrl(
        store: PurchaseStore?,
        productIdentifier: String,
        managementUrl: String?,
    ): String? = when (store) {
        // Why: the subscription's own page is where Google Play offers to fix its payment.
        PurchaseStore.PLAY_STORE -> buildPlaySubscriptionUrl(productIdentifier)

        // Why: the App Store's payment page only opens on Apple's devices; elsewhere the account's page has the payment.
        PurchaseStore.APP_STORE -> if (appSubscriptionCatalog.store == PurchaseStore.APP_STORE) {
            APP_STORE_PAYMENT_URL
        } else {
            APPLE_ACCOUNT_URL
        }

        PurchaseStore.WEB -> managementUrl

        null -> null
    }

    private companion object {
        const val APP_STORE_PAYMENT_URL = "https://apps.apple.com/account/billing"
        const val APPLE_ACCOUNT_URL = "https://account.apple.com/"
    }
}
