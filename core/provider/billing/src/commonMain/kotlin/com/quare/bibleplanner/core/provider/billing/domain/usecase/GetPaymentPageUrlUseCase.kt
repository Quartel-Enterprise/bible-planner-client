package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchasedSubscription
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.buildPlaySubscriptionUrl

internal class GetPaymentPageUrlUseCase(
    private val appSubscriptionCatalog: AppSubscriptionCatalog,
) : GetPaymentPageUrl {
    override fun invoke(status: SubscriptionStatus): String? {
        val subscription = status as? PurchasedSubscription
        return when (subscription?.store) {
            // Why: the subscription's own page is where Google Play offers to fix its payment.
            PurchaseStore.PLAY_STORE -> buildPlaySubscriptionUrl(subscription.productIdentifier)

            // Why: the App Store's payment page only opens on Apple's devices; elsewhere the account's page has the payment.
            PurchaseStore.APP_STORE -> if (appSubscriptionCatalog.store == PurchaseStore.APP_STORE) {
                APP_STORE_PAYMENT_URL
            } else {
                APPLE_ACCOUNT_URL
            }

            PurchaseStore.WEB -> subscription.managementUrl

            null -> null
        }
    }

    private companion object {
        const val APP_STORE_PAYMENT_URL = "https://apps.apple.com/account/billing"
        const val APPLE_ACCOUNT_URL = "https://account.apple.com/"
    }
}
