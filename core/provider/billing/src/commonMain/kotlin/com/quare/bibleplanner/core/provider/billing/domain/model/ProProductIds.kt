package com.quare.bibleplanner.core.provider.billing.domain.model

internal object ProProductIds {
    // Why: the iPhone, iPad and Mac apps are one App Store record (a universal purchase), so they sell the same products.
    const val APPLE_MONTHLY = "com.quare.bibleplanner.premium.monthly"
    const val APPLE_ANNUAL = "com.quare.bibleplanner.premium.annual"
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
