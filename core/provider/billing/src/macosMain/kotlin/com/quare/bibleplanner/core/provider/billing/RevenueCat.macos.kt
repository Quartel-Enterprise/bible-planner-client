package com.quare.bibleplanner.core.provider.billing

import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreBilling

/*
 * Why: the Mac is a platform of the iOS app's App Store Connect record (universal purchase), so it shares its
 * RevenueCat app and key. A debug build buys from RevenueCat's Test Store, as the iOS and Android debug builds do.
 */
fun configureMacStoreBilling(
    macStoreBilling: MacStoreBilling,
    isDebug: Boolean,
) {
    macStoreBilling.configure(
        apiKey = if (isDebug) {
            BuildKonfig.REVENUECAT_TEST_API_KEY
        } else {
            BuildKonfig.REVENUECAT_APP_STORE_API_KEY
        },
    )
}
