package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeOptionFlow
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.feature.login.presentation.factory.DesktopAuthSuccessHtmlFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/*
 * Why: rendering errors (e.g. a missing classpath resource) are emitted as Result.failure so the
 * sign-in shows a plain page instead of failing for it.
 */
internal class GetDesktopAuthSuccessHtmlFlow(
    private val getThemeOptionFlow: GetThemeOptionFlow,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val desktopAuthSuccessHtmlFactory: DesktopAuthSuccessHtmlFactory,
) {
    operator fun invoke(isSignedIn: Boolean = true): Flow<Result<String>> = combine(
        getThemeOptionFlow(),
        getAppLanguageFlow(),
    ) { theme, language ->
        desktopAuthSuccessHtmlFactory.create(
            theme = theme,
            language = language,
            isSignedIn = isSignedIn,
        )
    }
}
