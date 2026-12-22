package com.quare.bibleplanner.core.model.legal

/*
 * Why: the two legal texts the app draws itself. slug is the page's name on the site, in its address
 * (www.bibleplanner.app/privacy) and in its Markdown's (www.bibleplanner.app/legal/privacy.en.md); url is the page
 * the web opens instead.
 */
enum class LegalPage(
    val slug: String,
    val url: String,
) {
    PRIVACY_POLICY(
        slug = "privacy",
        url = LegalUrl.PRIVACY_POLICY,
    ),
    TERMS_OF_SERVICE(
        slug = "terms",
        url = LegalUrl.TERMS_OF_SERVICE,
    ),
}
