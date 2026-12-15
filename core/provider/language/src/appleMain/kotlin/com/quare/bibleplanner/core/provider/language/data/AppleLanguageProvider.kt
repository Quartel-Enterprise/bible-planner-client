package com.quare.bibleplanner.core.provider.language.data

import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage
import com.quare.bibleplanner.core.utils.locale.toAppleLanguage
import platform.Foundation.NSGlobalDomain
import platform.Foundation.NSUserDefaults

internal class AppleLanguageProvider : LanguageProvider {
    override fun getDeviceLanguage(): Language {
        val globalPrefs = NSUserDefaults.standardUserDefaults.persistentDomainForName(NSGlobalDomain)

        @Suppress("UNCHECKED_CAST")
        val systemLanguages = globalPrefs?.get("AppleLanguages") as? List<String>
        return systemLanguages?.firstOrNull()?.toAppleLanguage() ?: Language.ENGLISH
    }

    override fun getAppLanguage(): Language = readAppLanguage()
}
