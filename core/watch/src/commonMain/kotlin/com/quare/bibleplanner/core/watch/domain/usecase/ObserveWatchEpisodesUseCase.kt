package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeCatalog
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class ObserveWatchEpisodesUseCase(
    private val observeEpisodeCatalog: ObserveEpisodeCatalog,
    private val getAppLanguage: GetAppLanguageFlow,
    private val observeIsProUser: ObserveIsProUser,
) : ObserveWatchEpisodes {
    override fun invoke(): Flow<WatchEpisodesModel> = combine(
        observeEpisodeCatalog(),
        getAppLanguage(),
        observeIsProUser(),
    ) { catalog, language, isPro ->
        WatchEpisodesModel(
            catalog = catalog,
            language = language,
            isPro = isPro,
        )
    }
}
