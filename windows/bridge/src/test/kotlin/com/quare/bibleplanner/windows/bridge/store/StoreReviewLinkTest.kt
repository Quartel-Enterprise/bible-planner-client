package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.domain.usecase.GetAppReviewLinkUseCase
import com.quare.bibleplanner.core.provider.platform.domain.usecase.GetAppStoreLinkUseCase
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StoreReviewLinkTest {
    @Test
    fun `GIVEN Windows WHEN getting the review link THEN it is the only Store address the app opens`() {
        // Given
        val getReviewLink = GetAppReviewLinkUseCase(
            platform = Platform.Desktop.Windows,
            getAppStoreLink = GetAppStoreLinkUseCase(
                platform = Platform.Desktop.Windows,
                languageProvider = EnglishLanguageProvider,
            ),
        )

        // When
        val link = getReviewLink()

        // Then
        assertEquals(readContractLines("store-review-link.txt"), listOf(link))
    }
}

private object EnglishLanguageProvider : LanguageProvider {
    override fun getDeviceLanguage(): Language = Language.ENGLISH

    override fun getAppLanguage(): Language = Language.ENGLISH
}
