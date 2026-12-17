package com.quare.bibleplanner.core.provider.billing.domain.model

internal object ProProductIds {
    const val APPLE_MONTHLY = "com.quare.bibleplanner.premium.monthly"
    const val APPLE_ANNUAL = "com.quare.bibleplanner.premium.annual"

    // Why: the Mac app is an App Store Connect app of its own, and a product ID can't be reused across apps.
    const val MAC_MONTHLY = "com.quare.bibleplanner.macos.premium.monthly"
    const val MAC_ANNUAL = "com.quare.bibleplanner.macos.premium.annual"
    const val PLAY_MONTHLY = "bibleplanner.premium:bibleplanner-premium-month"
    const val PLAY_ANNUAL = "bibleplanner.premium:bibleplanner-premium-year"
    const val WEB_MONTHLY = "prod_web_2"
    const val WEB_ANNUAL = "prod_web_2_yearly"
    const val LEGACY_WEB_MONTHLY = "prod_web_1"
    const val LEGACY_WEB_ANNUAL = "prod_web_1_yearly"

    // Why: debug builds buy from RevenueCat's Test Store, whose products every app sells.
    const val TEST_MONTHLY = "monthly_test"
    const val TEST_ANNUAL = "yearly_test"
}
