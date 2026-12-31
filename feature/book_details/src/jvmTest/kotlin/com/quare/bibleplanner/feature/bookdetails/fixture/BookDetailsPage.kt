package com.quare.bibleplanner.feature.bookdetails.fixture

import androidx.lifecycle.SavedStateHandle
import com.quare.bibleplanner.core.books.domain.BookCompletionNotifier
import com.quare.bibleplanner.core.books.domain.usecase.GetBookByIdFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.UpdateBookReadStatusUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.testing.FakeOwnReadingMarks
import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.covers.presentation.finale.BookFinalePlayerFactory
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsCovers
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

// The page of one book, open, with what it reads, where it navigates and what it tracks.
internal class BookDetailsPage(
    scope: CoroutineScope,
    database: AppDatabase,
    bookId: BookId,
    books: List<BookDataModel>,
    savedStateHandle: SavedStateHandle,
    covers: BookDetailsCovers,
    bookFinales: BookFinales,
) {
    private val navigator = Navigator()
    private val recordedCommands = mutableListOf<NavigationCommand>()
    private val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    val commands: List<NavigationCommand> = recordedCommands
    val trackedEvents: List<Pair<String, Map<String, Any>>> = recordedEvents
    val loginNudgeRequests = MutableStateFlow(0)
    val finalesMarkedSeen = mutableListOf<BookId>()
    val repository = FakeBooksRepository(books)
    val viewModel = BookDetailsViewModel(
        booksRepository = repository,
        markBookRead = UpdateBookReadStatusUseCase(
            bookDao = database.bookDao(),
            chapterDao = database.chapterDao(),
            verseDao = database.verseDao(),
            currentTimestampProvider = { TIMESTAMP },
            trackEvent = { _, _ -> },
            ownReadingMarks = FakeOwnReadingMarks(),
            bookCompletionNotifier = BookCompletionNotifier(FakeOwnReadingMarks()),
        ),
        requestLoginNudgeIfNeeded = { loginNudgeRequests.value++ },
        navigator = navigator,
        savedStateHandle = savedStateHandle,
        platform = Platform.Android,
        route = BookDetailsNavRoute(bookId.name),
        bookGroupMapper = BookGroupMapper(),
        trackEvent = { name, params -> recordedEvents += name to params },
        getBookByIdFlow = GetBookByIdFlowUseCase(repository),
        covers = covers,
        bookFinales = bookFinales,
        finalePlayerFactory = BookFinalePlayerFactory(
            markBookFinaleSeen = { book -> finalesMarkedSeen += book },
            applicationScope = ApplicationScope(scope),
            trackEvent = { name, params -> recordedEvents += name to params },
        ),
    )

    init {
        scope.launch { navigator.commands.collect(recordedCommands::add) }
    }

    private companion object {
        const val TIMESTAMP = 1_000L
    }
}
