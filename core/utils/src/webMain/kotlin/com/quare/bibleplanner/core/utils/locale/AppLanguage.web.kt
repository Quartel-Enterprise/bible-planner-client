package com.quare.bibleplanner.core.utils.locale

private const val LANGUAGES_SEPARATOR = ","
private val appliedLanguage = AppliedLanguage(readFallback = ::readBrowserLanguage)

actual fun readAppLanguage(): Language = appliedLanguage.read()

// Why: the web's ApplyLocale, so the bundled strings follow the language the user picked, not the browser's.
fun applyAppLanguage(language: Language) {
    appliedLanguage.apply(language)
}

// Why: the browser's language, which the app language falls back to until the user picks one.
private fun readBrowserLanguage(): Language =
    resolveBrowserLanguage(readNavigatorLanguages().split(LANGUAGES_SEPARATOR))

// Why: the device language on the web, the browser's first language as Android reads its locale.
fun readDeviceLanguage(): Language = resolveDeviceLanguage(readNavigatorLanguage())

// Why: joined into one string, since a JS array doesn't cross js() as a Kotlin list; navigator.language when empty.
@OptIn(ExperimentalWasmJsInterop::class)
private fun readNavigatorLanguage(): String = js("navigator.language")

@OptIn(ExperimentalWasmJsInterop::class)
private fun readNavigatorLanguages(): String =
    js("navigator.languages.length > 0 ? navigator.languages.join(',') : navigator.language")
