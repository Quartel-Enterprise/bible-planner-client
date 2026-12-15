@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetContrastTypeFlow
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeOptionFlow
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.applanguage.domain.ApplyLocale
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import org.koin.mp.KoinPlatform

/*
 * Why: the preferences the whole page follows, as the Compose root's AppViewModel gives its theme and contrast: theme
 * is "light", "dark" or "system", contrast "standard", "medium" or "high", and locale the app language's tag ("en",
 * "pt-BR", "es"), which falls back to the browser's language until the user picks one.
 */
class JsAppPreferences internal constructor(
    val theme: String,
    val contrast: String,
    val locale: String,
)

/*
 * Why: the theme and language sheets only store the user's choice; on the other platforms the app root applies it.
 * React keeps one of these at its root and applies what it reports to the page.
 */
class AppPreferencesPresenter {
    private val koin = KoinPlatform.getKoin()
    private val scope = MainScope()
    private val applyLocale = koin.get<ApplyLocale>()

    /*
     * Why: applied before React hears of it, so the bundled strings its screens then read come in the new language;
     * ObserveAppLocale applies it too, but only once the app's content has initialized the books.
     */
    private val appLanguage = koin.get<GetAppLanguageFlow>()().onEach(applyLocale::invoke)
    private val preferences = combine(
        koin.get<GetThemeOptionFlow>()(),
        koin.get<GetContrastTypeFlow>()(),
        appLanguage,
    ) { theme, contrast, language ->
        Triple(
            first = theme.toKey(),
            second = contrast.toKey(),
            third = language.toLocaleTag(),
        )
    }.distinctUntilChanged()
        .map { (theme, contrast, locale) ->
            JsAppPreferences(
                theme = theme,
                contrast = contrast,
                locale = locale,
            )
        }

    fun observePreferences(onChange: (JsAppPreferences) -> Unit): JsWatch {
        val watch = FlowWatcher(
            flow = preferences,
            scope = scope,
        ).observe(onChange)
        return JsWatch(watch::cancel)
    }

    fun dispose() {
        scope.cancel()
    }
}
