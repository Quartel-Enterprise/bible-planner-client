package com.quare.bibleplanner.core.provider.language.data

import android.content.res.Resources
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.readAppLanguage
import com.quare.bibleplanner.core.utils.locale.toLanguage

internal class AndroidLanguageProvider : LanguageProvider {
    override fun getDeviceLanguage(): Language = Resources
        .getSystem()
        .configuration.locales[0]
        .toLanguage()

    override fun getAppLanguage(): Language = readAppLanguage()
}
