package com.quare.bibleplanner.core.provider.billing.mapper

internal class ManagementUrlMapper {
    /*
     * Why: the customer's own URL follows whichever of their subscriptions expires last, so the URL of the
     * subscription behind the entitlement comes first. Only an https page is kept, since the app opens it as is,
     * with the scheme in lowercase: Android matches it to a browser case-sensitively.
     */
    fun map(
        subscriptionUrl: String?,
        customerUrl: String?,
    ): String? = listOfNotNull(subscriptionUrl, customerUrl)
        .map(String::trim)
        .firstOrNull(::isHttpsPage)
        ?.let { url -> HTTPS_PREFIX + url.substring(HTTPS_PREFIX.length) }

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

    private companion object {
        const val HTTPS_PREFIX = "https://"
        const val HOST_END_CHARS = "/?#"
    }
}
