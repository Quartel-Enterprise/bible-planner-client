package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.books.presentation.model.getBookGroupTitles
import com.quare.bibleplanner.core.books.presentation.model.getBookTestamentTitles
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetContrastTypeFlow
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeOptionFlow
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.feature.applanguage.domain.ApplyLocale
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.app.AppState
import com.quare.bibleplanner.windows.bridge.screen.app.ObserveAppState
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.json.Json
import org.koin.core.Koin

internal fun createAppScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val scope = MainScope()
    val applyLocale = koin.get<ApplyLocale>()
    val observeAppState = ObserveAppState(
        themes = koin.get<GetThemeOptionFlow>()(),
        contrasts = koin.get<GetContrastTypeFlow>()(),
        // Why: applied before the app hears of it, so the strings its screens then read come in the new language.
        languages = koin.get<GetAppLanguageFlow>()().onEach(applyLocale::invoke),
        getBookNames = ::getBookNames,
        getBookGroupTitles = ::getBookGroupTitles,
        getTestamentTitles = ::getBookTestamentTitles,
    )
    return ViewModelBridgeScreen(
        stateWatcher = FlowWatcher(
            flow = observeAppState(),
            scope = scope,
        ),
        encodeState = { state -> json.encodeToJsonElement(AppState.serializer(), state.getOrThrow()) },
        watchActions = {},
        handleEvent = { error("The app screen has no events") },
        clear = scope::cancel,
    )
}
