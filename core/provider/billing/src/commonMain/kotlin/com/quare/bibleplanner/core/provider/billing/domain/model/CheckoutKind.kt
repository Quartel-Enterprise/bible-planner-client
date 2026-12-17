package com.quare.bibleplanner.core.provider.billing.domain.model

/*
 * Why: where a purchase is paid is the billing binding's to say, not the platform's: the jvm target reports a Mac
 * when it runs on one, yet pays in a browser tab like the web, while the Mac app pays in the Mac App Store's sheet.
 */
enum class CheckoutKind {
    STORE_SHEET,
    BROWSER_TAB,
}
