package com.quare.bibleplanner.core.provider.platform.domain.usecase

import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import com.quare.bibleplanner.core.utils.locale.Language

class GetAppStoreLinkUseCase(
    private val platform: Platform,
    private val languageProvider: LanguageProvider,
) {
    // Why: a platform with no store of its own gets the website, which links to the apps.
    operator fun invoke(): String = when (platform) {
        Platform.Ios -> invoke(RatingStore.APP_STORE)
        Platform.Android -> invoke(RatingStore.PLAY_STORE)
        is Platform.Desktop, Platform.Web -> WEBSITE_URL
    }

    operator fun invoke(store: RatingStore): String = when (store) {
        RatingStore.PLAY_STORE ->
            "https://play.google.com/store/apps/details?id=$ANDROID_PACKAGE_NAME&hl=${getAndroidLocale()}"

        RatingStore.APP_STORE ->
            "https://apps.apple.com/${getIosLocale()}/app/bible-planner-reading-plans/$APP_STORE_ID"
    }

    private fun getIosLocale(): String = when (languageProvider.getAppLanguage()) {
        Language.PORTUGUESE_BRAZIL -> "br"
        Language.SPANISH -> "es"
        Language.ENGLISH -> "us"
    }

    private fun getAndroidLocale(): String = when (languageProvider.getAppLanguage()) {
        Language.PORTUGUESE_BRAZIL -> "pt-BR"
        Language.SPANISH -> "es"
        Language.ENGLISH -> "en"
    }

    // Why: web/public/download, the page the phone app's QR code opens, holds the same two ids: change both.
    companion object {
        internal const val APP_STORE_ID = "id6756151777"
        private const val ANDROID_PACKAGE_NAME = "com.quare.bibleplanner"
        private const val WEBSITE_URL = "https://bibleplanner.app"
    }
}
