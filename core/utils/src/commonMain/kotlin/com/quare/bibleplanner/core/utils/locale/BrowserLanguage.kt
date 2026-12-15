package com.quare.bibleplanner.core.utils.locale

private const val TAG_SEPARATOR = '-'

/*
 * Why: the web's browser language, picked as React's resolveLocale picks it, so the strings of both sides agree
 * before the stored language loads: the first tag whose base language the app has (pt-PT gets Brazilian Portuguese,
 * es-MX Spanish), and English otherwise.
 */
internal fun resolveBrowserLanguage(tags: List<String>): Language = tags.firstNotNullOfOrNull { tag ->
    when (tag.substringBefore(TAG_SEPARATOR).lowercase()) {
        "en" -> Language.ENGLISH
        "pt" -> Language.PORTUGUESE_BRAZIL
        "es" -> Language.SPANISH
        else -> null
    }
} ?: Language.ENGLISH
