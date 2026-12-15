package com.quare.bibleplanner.core.utils.locale

import java.util.Locale

actual fun readAppLanguage(): Language {
    val locale = Locale.getDefault()
    return toLanguage(
        language = locale.language,
        country = locale.country,
    )
}
