package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/*
 * Why: an in-app language switch reloads the book names, so a screen never mixes two languages. They are read in the
 * language that arrived, since the app may still be on the old one when it does.
 */
internal class EpisodeLocaleObserver(
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val loadEpisodeBookNames: LoadEpisodeBookNames,
) {
    fun observeLocale(): Flow<EpisodeLocaleModel> = getAppLanguageFlow()
        .distinctUntilChanged()
        .map { language ->
            EpisodeLocaleModel(
                language = language,
                bookNames = loadEpisodeBookNames(language),
            )
        }
}
