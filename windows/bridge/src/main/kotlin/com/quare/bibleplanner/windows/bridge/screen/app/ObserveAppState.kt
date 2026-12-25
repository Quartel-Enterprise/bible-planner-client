package com.quare.bibleplanner.windows.bridge.screen.app

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ObserveAppState(
    private val themes: Flow<Theme>,
    private val languages: Flow<Language>,
    private val getBookNames: (Language) -> Map<BookId, String>,
) {
    operator fun invoke(): Flow<AppState> = combine(
        themes,
        languages,
        ::Pair,
    ).distinctUntilChanged().mapToState()

    private fun Flow<Pair<Theme, Language>>.mapToState(): Flow<AppState> = map { (theme, language) ->
        AppState(
            theme = theme.name,
            locale = language.toLocaleTag(),
            bookNames = getBookNames(language).mapKeys { (bookId, _) -> bookId.name },
        )
    }
}
