package com.quare.bibleplanner.core.utils.locale

private const val PORTUGUESE_BRAZIL_TAG = "pt-BR"
private const val SPANISH_PREFIX = "es"

actual fun readAppLanguage(): Language = readNavigatorLanguage().toWebLanguage()

private fun String.toWebLanguage(): Language = when {
    equals(PORTUGUESE_BRAZIL_TAG, ignoreCase = true) -> Language.PORTUGUESE_BRAZIL
    startsWith(SPANISH_PREFIX) -> Language.SPANISH
    else -> Language.ENGLISH
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun readNavigatorLanguage(): String = js("navigator.language")
