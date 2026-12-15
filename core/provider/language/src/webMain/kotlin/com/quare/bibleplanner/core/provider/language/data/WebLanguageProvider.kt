package com.quare.bibleplanner.core.provider.language.data

import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage

// Why: the web has no device language apart from the browser's, which is also the one the app shows.
internal class WebLanguageProvider : LanguageProvider {
    override fun getDeviceLanguage(): Language = readAppLanguage()

    override fun getAppLanguage(): Language = readAppLanguage()
}
