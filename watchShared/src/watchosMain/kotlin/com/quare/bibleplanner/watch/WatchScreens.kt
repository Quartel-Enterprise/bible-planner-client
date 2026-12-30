package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.episodes.domain.model.isIntroduction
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
import com.quare.bibleplanner.core.watch.presentation.nowplaying.WatchNowPlayingPresenter
import com.quare.bibleplanner.core.watch.presentation.nowplaying.WatchNowPlayingUiAction
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderPresenter
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiAction
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiState
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayPresenter
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiAction
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionPresenter
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionUiAction
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

object WatchScreens {
    private val koin get() = KoinPlatform.getKoin()

    // Why: this presenter asks nothing of its screen, so its holder has no actions.
    @Throws(Exception::class)
    fun createConnect(): WatchPresenterHolder<WatchConnectPresenter, WatchConnectUiState, Unit> = createHolder(
        getUiState = WatchConnectPresenter::uiState,
        getUiAction = { emptyFlow() },
    )

    @Throws(Exception::class)
    fun createNowPlaying(): WatchPresenterHolder<
        WatchNowPlayingPresenter,
        WatchNowPlayingState,
        WatchNowPlayingUiAction,
    > =
        createHolder(
            getUiState = { presenter -> presenter.uiState.map(::WatchNowPlayingState) },
            getUiAction = WatchNowPlayingPresenter::uiAction,
        )

    @Throws(Exception::class)
    fun createToday(): WatchPresenterHolder<WatchTodayPresenter, WatchTodayUiState, WatchTodayUiAction> = createHolder(
        getUiState = WatchTodayPresenter::uiState,
        getUiAction = WatchTodayPresenter::uiAction,
    )

    @Throws(Exception::class)
    fun createDay(
        day: PlanDayLocationModel,
    ): WatchPresenterHolder<WatchDayPresenter, WatchDayUiState, WatchDayUiAction> = createHolder(
        day,
        getUiState = WatchDayPresenter::uiState,
        getUiAction = WatchDayPresenter::uiAction,
    )

    // Why: with no rowIndex it opens the day's first chapter still to be read.
    @Throws(Exception::class)
    fun createReader(
        day: PlanDayLocationModel,
        rowIndex: Int?,
    ): WatchPresenterHolder<WatchReaderPresenter, WatchReaderUiState, WatchReaderUiAction> = createHolder(
        day,
        rowIndex,
        getUiState = WatchReaderPresenter::uiState,
        getUiAction = WatchReaderPresenter::uiAction,
    )

    // Why: with no rowIndex it plays the day's reading from its first chapter still to be read.
    @Throws(Exception::class)
    fun createListening(
        day: PlanDayLocationModel,
        rowIndex: Int?,
    ): WatchPresenterHolder<WatchListeningPresenter, WatchListeningUiState, WatchListeningUiAction> = createHolder(
        day,
        rowIndex,
        getUiState = WatchListeningPresenter::uiState,
        getUiAction = WatchListeningPresenter::uiAction,
    )

    @Throws(Exception::class)
    fun createEpisodes(): WatchPresenterHolder<WatchEpisodesPresenter, WatchEpisodesUiState, WatchEpisodesUiAction> =
        createHolder(
            getUiState = WatchEpisodesPresenter::uiState,
            getUiAction = WatchEpisodesPresenter::uiAction,
        )

    @Throws(Exception::class)
    fun createEpisodeList(): WatchPresenterHolder<
        WatchEpisodeListPresenter,
        WatchEpisodeListUiState,
        WatchEpisodeListUiAction,
    > =
        createHolder(
            getUiState = WatchEpisodeListPresenter::uiState,
            getUiAction = WatchEpisodeListPresenter::uiAction,
        )

    @Throws(Exception::class)
    fun createEpisodePlayer(
        bookId: BookId,
        episodeNumber: Int,
        shouldResume: Boolean,
    ): WatchPresenterHolder<WatchEpisodePlayerPresenter, WatchEpisodePlayerUiState, WatchEpisodePlayerUiAction> =
        createHolder(
            bookId,
            episodeNumber,
            shouldResume,
            getUiState = WatchEpisodePlayerPresenter::uiState,
            getUiAction = WatchEpisodePlayerPresenter::uiAction,
        )

    // Why: this presenter asks nothing of its screen, so its holder has no actions.
    @Throws(Exception::class)
    fun createChapter(
        bookId: BookId,
        chapterNumber: Int,
    ): WatchPresenterHolder<WatchChapterPresenter, WatchChapterUiState, Unit> = createHolder(
        bookId,
        chapterNumber,
        getUiState = WatchChapterPresenter::uiState,
        getUiAction = { emptyFlow() },
    )

    @Throws(Exception::class)
    fun createDayComplete(
        day: PlanDayLocationModel,
    ): WatchPresenterHolder<WatchDayCompletePresenter, WatchDayCompleteUiState, WatchDayCompleteUiAction> =
        createHolder(
            day,
            getUiState = WatchDayCompletePresenter::uiState,
            getUiAction = WatchDayCompletePresenter::uiAction,
        )

    @Throws(Exception::class)
    fun createBibleVersion(): WatchPresenterHolder<
        WatchBibleVersionPresenter,
        WatchBibleVersionUiState,
        WatchBibleVersionUiAction,
    > =
        createHolder(
            getUiState = WatchBibleVersionPresenter::uiState,
            getUiAction = WatchBibleVersionPresenter::uiAction,
        )

    @Throws(Exception::class)
    fun trackScreen(screen: WatchScreen) {
        koin.get<TrackWatchScreen>()(screen)
    }

    // Why: book names are bundled strings of the shared code.
    fun getBookName(bookId: BookId): String = bookId.getBookName()

    fun isIntroductionEpisode(episodeNumber: Int): Boolean = isIntroduction(episodeNumber)

    fun getReadingLabel(passages: List<PassageModel>): String = passages.getReadingLabel()

    // Why: every presenter takes the scope of its screen last, after its own parameters.
    private inline fun <reified Presenter : Any, UiState : Any, UiAction : Any> createHolder(
        vararg parameters: Any?,
        getUiState: (Presenter) -> Flow<UiState>,
        getUiAction: (Presenter) -> Flow<UiAction>,
    ): WatchPresenterHolder<Presenter, UiState, UiAction> {
        val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val presenter = koin.get<Presenter> { parametersOf(*parameters, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = getUiState(presenter),
            uiAction = getUiAction(presenter),
            coroutineScope = coroutineScope,
        )
    }
}
