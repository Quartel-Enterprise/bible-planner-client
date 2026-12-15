package com.quare.bibleplanner.core.utils.locale

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

actual fun readAppLanguage(): Language {
    val languageTag = NSLocale.preferredLanguages.firstOrNull() as? String ?: return Language.ENGLISH
    return languageTag.toAppleLanguage()
}

fun String.toAppleLanguage(): Language {
    val parts = replace("_", "-").split("-")
    return toLanguage(
        language = parts.getOrNull(0).orEmpty(),
        country = parts.getOrNull(1).orEmpty(),
    )
}
