package com.quare.bibleplanner.core.utils.locale

// Why: the language the app shows, as each platform applies it, the one Compose resources used to read on its own.
expect fun readAppLanguage(): Language

// Why: Android and the JVM name a locale by its language and country codes, and read them into a Language here.
fun toLanguage(
    language: String,
    country: String,
): Language = when {
    language == "pt" && country == "BR" -> Language.PORTUGUESE_BRAZIL
    language.startsWith("es") -> Language.SPANISH
    else -> Language.ENGLISH
}
