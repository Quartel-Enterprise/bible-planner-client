package com.quare.bibleplanner.core.utils.locale

private const val PORTUGUESE_BRAZIL_TAG = "pt-BR"
private const val SPANISH_PREFIX = "es"

private val appliedLanguage = AppliedLanguage(readFallback = ::readBrowserLanguage)

actual fun readAppLanguage(): Language = appliedLanguage.read()

// Why: the web's ApplyLocale, so the bundled strings follow the language the user picked, not the browser's.
fun applyAppLanguage(language: Language) {
    appliedLanguage.apply(language)
}

// Why: the device language on the web, which the app language falls back to until the user picks one.
fun readBrowserLanguage(): Language = readNavigatorLanguage().toWebLanguage()

private fun String.toWebLanguage(): Language = when {
    equals(PORTUGUESE_BRAZIL_TAG, ignoreCase = true) -> Language.PORTUGUESE_BRAZIL
    startsWith(SPANISH_PREFIX) -> Language.SPANISH
    else -> Language.ENGLISH
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun readNavigatorLanguage(): String = js("navigator.language")
