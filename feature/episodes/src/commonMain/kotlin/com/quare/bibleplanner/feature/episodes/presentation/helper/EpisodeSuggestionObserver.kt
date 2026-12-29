package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeSuggestionSelector
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.plan.domain.usecase.ObserveUnreadPlanBooks
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeCatalogInputModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: the suggestion depends on the catalog, the subscription and the plan only, so a search never picks it again.
internal class EpisodeSuggestionObserver(
    private val suggestionSelector: EpisodeSuggestionSelector,
    private val observeIsProUser: ObserveIsProUser,
    private val observeUnreadPlanBooks: ObserveUnreadPlanBooks,
) {
    private val planTimeout: Duration = 1.seconds

    fun observe(catalog: Flow<EpisodeCatalogModel>): Flow<EpisodeCatalogInputModel> = combine(
        catalog,
        observeIsProUser().distinctUntilChanged(),
        observePlanBooks(),
    ) { catalogModel, isPro, planBookIds ->
        EpisodeCatalogInputModel(
            catalog = catalogModel,
            isPro = isPro,
            suggestion = (catalogModel as? EpisodeCatalogModel.Loaded)?.let { loaded ->
                suggestionSelector.findSuggestionOrNull(
                    seriesProgress = loaded.series,
                    isPro = isPro,
                    planBookIds = planBookIds,
                )
            },
        )
    }

    /*
     * Why: the tab waits for the plan, so its first card doesn't change under a finger once the plan loads, but only for
     * so long: a slow plan shows the tab without its book, and one that fails leaves it unsuggested.
     */
    private fun observePlanBooks(): Flow<List<BookId>> = channelFlow {
        val fallback = launch {
            delay(planTimeout)
            send(emptyList())
        }
        observeUnreadPlanBooks()
            .catch { emit(emptyList()) }
            .collect { bookIds ->
                fallback.cancel()
                send(bookIds)
            }
    }.distinctUntilChanged()
}
