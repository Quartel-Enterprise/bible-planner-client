package com.quare.bibleplanner.windows.bridge.screen.app

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.books.presentation.model.key
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportContact
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ObserveAppState(
    private val themes: Flow<Theme>,
    private val contrasts: Flow<ContrastType>,
    private val languages: Flow<Language>,
    private val getBookNames: (Language) -> Map<BookId, String>,
    private val getBookGroupTitles: (Language) -> Map<BookGroup, String>,
    private val getTestamentTitles: (Language) -> Map<BookTestament, String>,
) {
    // Why: whoever watches a flow only logs its error, so it comes as a value the app can be told about.
    operator fun invoke(): Flow<Result<AppState>> = combine(
        themes,
        contrasts,
        languages,
        ::Triple,
    ).distinctUntilChanged()
        .mapToState()
        .map { state -> Result.success(state) }
        .catch { error -> emit(Result.failure(error)) }

    private fun Flow<Triple<Theme, ContrastType, Language>>.mapToState(): Flow<AppState> =
        map { (theme, contrast, language) ->
            AppState(
                theme = theme.name,
                contrast = contrast,
                locale = language.toLocaleTag(),
                bookNames = getBookNames(language).mapKeys { (bookId, _) -> bookId.name },
                bookGroupTitles = getBookGroupTitles(language).mapKeys { (group, _) -> group.key },
                testamentTitles = getTestamentTitles(language).mapKeys { (testament, _) -> testament.name },
                supportEmail = SupportContact.EMAIL,
            )
        }
}
