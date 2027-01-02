package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeOptionFlow
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.feature.login.presentation.factory.DesktopAuthSuccessHtmlFactory
import kotlinx.coroutines.flow.first

internal class GetDesktopAuthPageHtmlResult(
    private val getThemeOptionFlow: GetThemeOptionFlow,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val desktopAuthSuccessHtmlFactory: DesktopAuthSuccessHtmlFactory,
) {
    suspend operator fun invoke(isSignedIn: Boolean): Result<String> = desktopAuthSuccessHtmlFactory.create(
        theme = getThemeOptionFlow().first(),
        language = getAppLanguageFlow().first(),
        isSignedIn = isSignedIn,
    )
}
