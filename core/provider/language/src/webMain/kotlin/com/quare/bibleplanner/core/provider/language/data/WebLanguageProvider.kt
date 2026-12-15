package com.quare.bibleplanner.core.provider.language.data

import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage
import com.quare.bibleplanner.core.utils.locale.readBrowserLanguage

// Why: the web has no device language apart from the browser's; the app's is the user's choice once it is applied.
internal class WebLanguageProvider : LanguageProvider {
    override fun getDeviceLanguage(): Language = readBrowserLanguage()

    override fun getAppLanguage(): Language = readAppLanguage()
}
