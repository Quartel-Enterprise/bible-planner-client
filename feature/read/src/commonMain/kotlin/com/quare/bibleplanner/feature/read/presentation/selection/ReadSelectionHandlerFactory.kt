package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.read.domain.repository.PhraseHintRepository
import com.quare.bibleplanner.feature.read.domain.usecase.ReadSelectionUseCases
import kotlinx.coroutines.CoroutineScope

internal class ReadSelectionHandlerFactory(
    private val selectionUseCases: ReadSelectionUseCases,
    private val phraseHintRepository: PhraseHintRepository,
    private val navigator: Navigator,
    private val trackEvent: TrackEvent,
) {
    fun create(scope: CoroutineScope): ReadSelectionHandler = ReadSelectionHandler(
        selectionUseCases = selectionUseCases,
        phraseHintRepository = phraseHintRepository,
        navigator = navigator,
        trackEvent = trackEvent,
        phraseHighlighter = ReadPhraseHighlighter(
            scope = scope,
            selectionUseCases = selectionUseCases,
            trackEvent = trackEvent,
        ),
        scope = scope,
    )
}
