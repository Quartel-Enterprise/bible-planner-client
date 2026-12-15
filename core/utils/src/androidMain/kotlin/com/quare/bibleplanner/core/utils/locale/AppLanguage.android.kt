package com.quare.bibleplanner.core.utils.locale

import java.util.Locale

actual fun readAppLanguage(): Language = Locale.getDefault().toLanguage()

fun Locale.toLanguage(): Language = toLanguage(
    language = language,
    country = country,
)
