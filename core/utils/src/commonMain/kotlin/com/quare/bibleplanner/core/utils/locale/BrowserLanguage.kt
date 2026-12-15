package com.quare.bibleplanner.core.utils.locale

private const val TAG_SEPARATOR = '-'

/*
 * Why: the web's browser language, picked as React's resolveLocale picks it, so the strings of both sides agree
 * before the stored language loads: the first tag whose base language the app has (pt-PT gets Brazilian Portuguese,
 * es-MX Spanish), and English otherwise.
 */
internal fun resolveBrowserLanguage(tags: List<String>): Language = tags.firstNotNullOfOrNull { tag ->
    val baseLanguage = tag.toBaseLanguage()
    Language.entries.find { language -> language.toLocaleTag().toBaseLanguage() == baseLanguage }
} ?: Language.ENGLISH

/*
 * Why: the web's device language, which picks the payment method shown first (PIX only works in Brazil), so it keeps
 * Android's rule of a Brazilian Portuguese country instead of resolveBrowserLanguage's match on the language alone.
 */
internal fun resolveDeviceLanguage(tag: String): Language = toLanguage(
    language = tag.toBaseLanguage(),
    country = tag
        .substringAfter(
            delimiter = TAG_SEPARATOR,
            missingDelimiterValue = "",
        ).uppercase(),
)

private fun String.toBaseLanguage(): String = substringBefore(TAG_SEPARATOR).lowercase()
