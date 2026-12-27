package com.quare.bibleplanner.core.provider.billing.domain.model

// Why: each app that pays in the browser has its own purchase link, so RevenueCat tells their sales apart.
enum class BrowserCheckoutApp {
    WEB,
    WINDOWS,
}
