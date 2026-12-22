package com.quare.bibleplanner.core.model.legal

/*
 * Why: the two legal texts the app draws itself. slug is the page's name on the site, in its address
 * (www.bibleplanner.app/privacy) and in its Markdown's (www.bibleplanner.app/legal/privacy.en.md).
 */
enum class LegalPage(
    val slug: String,
) {
    PRIVACY_POLICY("privacy"),
    TERMS_OF_SERVICE("terms"),
}
