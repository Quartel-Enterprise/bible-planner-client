package com.quare.bibleplanner.core.utils.locale

import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

private const val APPLE_LANGUAGES_KEY = "AppleLanguages"

/*
 * Why: AppleLanguages is what the app-language screen writes and what Swift reads (NativeLocalization), so both see
 * the new language at once; preferredLanguages, which may lag behind that write, is only the fallback.
 */
actual fun readAppLanguage(): Language {
    val languageTag =
        NSUserDefaults.standardUserDefaults.stringArrayForKey(APPLE_LANGUAGES_KEY)?.firstOrNull() as? String
            ?: NSLocale.preferredLanguages.firstOrNull() as? String
            ?: return Language.ENGLISH
    return languageTag.toAppleLanguage()
}

fun String.toAppleLanguage(): Language {
    val parts = replace("_", "-").split("-")
    return toLanguage(
        language = parts.getOrNull(0).orEmpty(),
        country = parts.getOrNull(1).orEmpty(),
    )
}
