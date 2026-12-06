package com.quare.bibleplanner.core.provider.billing.mapper

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore

internal class ManagementUrlMapper {
    private val appStorePagePrefixes = listOf("https://play.google.com/", "https://apps.apple.com/")

    /*
     * Why: the customer's own URL follows whichever of their subscriptions expires last, so the URL of the
     * subscription behind the entitlement comes first. Only an https page is kept, since the app opens it as is,
     * with the scheme in lowercase: Android matches it to a browser case-sensitively. An app store's page can't
     * change a subscription made on the website, so for one of those it is another subscription's and is skipped.
     */
    fun map(
        store: PurchaseStore?,
        subscriptionUrl: String?,
        customerUrl: String?,
    ): String? = listOfNotNull(subscriptionUrl, customerUrl)
        .map(String::trim)
        .filter(::isHttpsPage)
        .map { url -> HTTPS_PREFIX + url.substring(HTTPS_PREFIX.length) }
        .firstOrNull { url -> store != PurchaseStore.WEB || !isAppStorePage(url) }

    private fun isHttpsPage(url: String): Boolean {
        val hasScheme = url.startsWith(
            prefix = HTTPS_PREFIX,
            ignoreCase = true,
        )
        val firstHostChar = url.getOrNull(HTTPS_PREFIX.length)
        return hasScheme &&
            firstHostChar != null &&
            firstHostChar !in HOST_END_CHARS &&
            url.none { char -> char.isWhitespace() || char.isISOControl() }
    }

    private fun isAppStorePage(url: String): Boolean = appStorePagePrefixes.any { prefix ->
        url.startsWith(
            prefix = prefix,
            ignoreCase = true,
        )
    }

    private companion object {
        const val HTTPS_PREFIX = "https://"
        const val HOST_END_CHARS = "/?#"
    }
}
