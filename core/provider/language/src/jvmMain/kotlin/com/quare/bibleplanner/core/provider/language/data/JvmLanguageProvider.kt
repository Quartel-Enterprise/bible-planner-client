package com.quare.bibleplanner.core.provider.language.data

import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage
import com.quare.bibleplanner.core.utils.locale.toLanguage

internal class JvmLanguageProvider : LanguageProvider {
    override fun getDeviceLanguage(): Language = toLanguage(
        language = System.getProperty("user.language").orEmpty(),
        country = System.getProperty("user.country").orEmpty(),
    )

    override fun getAppLanguage(): Language = readAppLanguage()
}
