package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

// Why: a subscription can only be changed or canceled by the store, and the app, that sold it.
enum class SubscriptionManagement {
    // Why: this app's store sells it, so the plan changes here and canceling opens the store's own page or sheet.
    IN_APP,

    // Why: the website's own subscription, which RevenueCat's customer portal changes and cancels.
    PORTAL,

    // Why: made on the website and seen in an app: its customer portal manages it, when RevenueCat handed one out.
    WEBSITE,

    // Why: made on Google Play and seen elsewhere: the Play page manages it, on the web too.
    GOOGLE_PLAY,

    // Why: made in the other Apple app (iPhone or Mac): this Apple device's subscriptions sheet lists it.
    APP_STORE_OTHER_APP,

    // Why: made on the App Store and seen off Apple's devices, where nothing can open Apple's subscriptions.
    APP_STORE_ELSEWHERE,

    // Why: Pro granted by the team, not bought, so there is no plan to change and nothing to cancel.
    GRANTED,
}
