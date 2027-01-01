package com.quare.bibleplanner.feature.login.presentation.mapper

import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.login.presentation.model.DesktopAuthSuccessStrings

/*
 * Why: hardcoded instead of Res.string because rendering is outside composition and
 * getString resolves the platform locale, not an arbitrary in-app Language.
 */
internal class LanguageToDesktopAuthSuccessStringsMapper {
    fun map(
        language: Language,
        isSignedIn: Boolean = true,
    ): DesktopAuthSuccessStrings = if (isSignedIn) mapSignedIn(language) else mapNotSignedIn(language)

    private fun mapSignedIn(language: Language): DesktopAuthSuccessStrings = when (language) {
        Language.PORTUGUESE_BRAZIL -> DesktopAuthSuccessStrings(
            heading = "Login concluído!",
            message = "Você pode fechar esta aba e voltar para o Bible Planner.",
            htmlLang = "pt-BR",
        )

        Language.SPANISH -> DesktopAuthSuccessStrings(
            heading = "¡Sesión iniciada!",
            message = "Puedes cerrar esta pestaña y volver a Bible Planner.",
            htmlLang = "es",
        )

        Language.ENGLISH -> DesktopAuthSuccessStrings(
            heading = "Signed in!",
            message = "You can close this tab and return to Bible Planner.",
            htmlLang = "en",
        )
    }

    private fun mapNotSignedIn(language: Language): DesktopAuthSuccessStrings = when (language) {
        Language.PORTUGUESE_BRAZIL -> DesktopAuthSuccessStrings(
            heading = "Login não concluído",
            message = "Feche esta aba e tente de novo no Bible Planner.",
            htmlLang = "pt-BR",
        )

        Language.SPANISH -> DesktopAuthSuccessStrings(
            heading = "No se inició la sesión",
            message = "Cierra esta pestaña e inténtalo de nuevo en Bible Planner.",
            htmlLang = "es",
        )

        Language.ENGLISH -> DesktopAuthSuccessStrings(
            heading = "Not signed in",
            message = "Close this tab and try again in Bible Planner.",
            htmlLang = "en",
        )
    }
}
