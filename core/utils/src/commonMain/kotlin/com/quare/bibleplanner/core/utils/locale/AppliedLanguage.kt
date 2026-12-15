package com.quare.bibleplanner.core.utils.locale

/*
 * Why: the web has no platform locale the app can set, as Android, the JVM and Apple do, so its ApplyLocale keeps the
 * user's choice here for readAppLanguage, which reads the browser's language until one arrives.
 */
internal class AppliedLanguage(
    private val readFallback: () -> Language,
) {
    private var language: Language? = null

    fun apply(language: Language) {
        this.language = language
    }

    fun read(): Language = language ?: readFallback()
}
