package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.domain.model.WatchScreen
import com.quare.bibleplanner.core.watch.domain.usecase.TrackWatchScreen
import com.quare.bibleplanner.core.watch.presentation.chapter.WatchChapterPresenter
import com.quare.bibleplanner.core.watch.presentation.chapter.WatchChapterUiState
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectPresenter
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectUiState
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPresenter
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayUiAction
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayUiState
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompletePresenter
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiAction
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiState
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListPresenter
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiAction
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListUiState
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerPresenter
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiAction
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesPresenter
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiAction
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningPresenter
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiAction
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderPresenter
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiAction
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiState
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayPresenter
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiAction
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

object WatchScreens {
    private val koin get() = KoinPlatform.getKoin()

    // Why: this presenter asks nothing of its screen, so its holder has no actions.
    @Throws(Exception::class)
    fun createConnect(): WatchPresenterHolder<WatchConnectPresenter, WatchConnectUiState, Unit> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchConnectPresenter> { parametersOf(coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = emptyFlow(),
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun createToday(): WatchPresenterHolder<WatchTodayPresenter, WatchTodayUiState, WatchTodayUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchTodayPresenter> { parametersOf(coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun createDay(
        day: PlanDayLocationModel,
    ): WatchPresenterHolder<WatchDayPresenter, WatchDayUiState, WatchDayUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchDayPresenter> { parametersOf(day, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    // Why: with no rowIndex it opens the day's first chapter still to be read.
    @Throws(Exception::class)
    fun createReader(
        day: PlanDayLocationModel,
        rowIndex: Int?,
    ): WatchPresenterHolder<WatchReaderPresenter, WatchReaderUiState, WatchReaderUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchReaderPresenter> { parametersOf(day, rowIndex, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    // Why: with no rowIndex it plays the day's reading from its first chapter still to be read.
    @Throws(Exception::class)
    fun createListening(
        day: PlanDayLocationModel,
        rowIndex: Int?,
    ): WatchPresenterHolder<WatchListeningPresenter, WatchListeningUiState, WatchListeningUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchListeningPresenter> { parametersOf(day, rowIndex, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun createEpisodes(): WatchPresenterHolder<WatchEpisodesPresenter, WatchEpisodesUiState, WatchEpisodesUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchEpisodesPresenter> { parametersOf(coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun createEpisodeList(): WatchPresenterHolder<
        WatchEpisodeListPresenter,
        WatchEpisodeListUiState,
        WatchEpisodeListUiAction,
    > {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchEpisodeListPresenter> { parametersOf(coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun createEpisodePlayer(
        bookId: BookId,
        episodeNumber: Int,
    ): WatchPresenterHolder<WatchEpisodePlayerPresenter, WatchEpisodePlayerUiState, WatchEpisodePlayerUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchEpisodePlayerPresenter> { parametersOf(bookId, episodeNumber, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    // Why: this presenter asks nothing of its screen, so its holder has no actions.
    @Throws(Exception::class)
    fun createChapter(
        bookId: BookId,
        chapterNumber: Int,
    ): WatchPresenterHolder<WatchChapterPresenter, WatchChapterUiState, Unit> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchChapterPresenter> { parametersOf(bookId, chapterNumber, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = emptyFlow(),
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun createDayComplete(
        day: PlanDayLocationModel,
    ): WatchPresenterHolder<WatchDayCompletePresenter, WatchDayCompleteUiState, WatchDayCompleteUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchDayCompletePresenter> { parametersOf(day, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun trackScreen(screen: WatchScreen) {
        koin.get<TrackWatchScreen>()(screen)
    }

    // Why: book names are bundled strings of the shared code.
    fun getBookName(bookId: BookId): String = bookId.getBookName()

    fun getReadingLabel(passages: List<PassageModel>): String = passages.getReadingLabel()

    private fun createScreenScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}
