package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.login.presentation.factory.DesktopAuthSuccessHtmlFactory
import com.quare.bibleplanner.feature.login.presentation.mapper.LanguageToDesktopAuthSuccessStringsMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

internal class GetDesktopAuthPageHtmlResultTest {
    private lateinit var getDesktopAuthPageHtmlResult: GetDesktopAuthPageHtmlResult
    private lateinit var language: MutableStateFlow<Language>

    @Test
    fun `GIVEN the language of the app WHEN the sign in ends THEN renders how it ended in that language`() = runTest {
        // Given
        prepareScenario()
        language.value = Language.PORTUGUESE_BRAZIL

        // When
        val pages = listOf(true, false).map { isSignedIn -> getDesktopAuthPageHtmlResult(isSignedIn).getOrThrow() }

        // Then
        assertTrue(pages[0].contains("Login concluído!"))
        assertTrue(pages[1].contains("Login não concluído"))
    }

    private fun prepareScenario() {
        language = MutableStateFlow(Language.ENGLISH)
        getDesktopAuthPageHtmlResult = GetDesktopAuthPageHtmlResult(
            getThemeOptionFlow = { MutableStateFlow(Theme.DARK) },
            getAppLanguageFlow = { language },
            desktopAuthSuccessHtmlFactory = DesktopAuthSuccessHtmlFactory(
                getResourcesAsTextResult = GetResourcesAsTextResult(),
                languageToDesktopAuthSuccessStringsMapper = LanguageToDesktopAuthSuccessStringsMapper(),
            ),
        )
    }
}
