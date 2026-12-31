package com.quare.bibleplanner.android.feature.bookfinale

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.feature.bookfinale.presentation.viewmodel.BookFinaleViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun BookFinaleNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane(),
) {
    val viewModel = koinViewModel<BookFinaleViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsState()
    ExpressiveTheme {
        BookFinaleContent(
            bookId = BookId.valueOf(bookId),
            uiState = uiState,
            onEvent = viewModel::onEvent,
        )
    }
}
