package com.quare.bibleplanner.core.provider.billing.mapper

private const val PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
private const val PLAY_PACKAGE_NAME = "com.quare.bibleplanner"
private const val PLAY_BASE_PLAN_SEPARATOR = ':'

// Why: with the plan's subscription ID Google Play opens that subscription's page, and its list without it.
fun buildPlaySubscriptionUrl(productIdentifier: String): String {
    val subscriptionId = productIdentifier.substringBefore(PLAY_BASE_PLAN_SEPARATOR)
    return "$PLAY_SUBSCRIPTIONS_URL?sku=$subscriptionId&package=$PLAY_PACKAGE_NAME"
}
