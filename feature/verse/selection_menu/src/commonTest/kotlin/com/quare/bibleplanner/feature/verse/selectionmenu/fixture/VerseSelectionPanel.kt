package com.quare.bibleplanner.feature.verse.selectionmenu.fixture

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quare.bibleplanner.core.books.domain.model.VersesShareContentModel
import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.verseannotations.domain.model.ChapterAnnotations
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.VerseSelectionViewModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiAction
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.utils.CustomColorCodeEditor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

/** The action panel over a chapter of Genesis, recording everything it asks of its collaborators. */
internal class VerseSelectionPanel(
    testScope: TestScope,
    initialSelection: VerseSelection,
    annotations: ChapterAnnotations,
    isPro: Boolean,
    isColorApplied: Boolean,
    isAddVerseNoteBlocked: Boolean,
) {
    private val navigator = Navigator()

    val selection = MutableStateFlow<VerseSelection?>(initialSelection)
    val viewModelStore = ViewModelStore()
    val actions = mutableListOf<VerseSelectionUiAction>()
    val commands = mutableListOf<NavigationCommand>()
    val appliedHighlights = mutableListOf<Pair<List<VerseRef>, HighlightColor>>()
    val toggledPhrases = mutableListOf<Pair<List<PhraseFragment>, HighlightColor>>()
    val savedLastColors = mutableListOf<HighlightColor>()
    val addedCustomColors = mutableListOf<HighlightColor.Custom>()
    val toggledSavedRefs = mutableListOf<List<VerseRef>>()
    val clearedCount = mutableListOf<Unit>()
    val wholeVersesCount = mutableListOf<Unit>()
    val trackedEvents = mutableListOf<String>()
    val trackedParams = mutableMapOf<String, Map<String, Any>>()

    val viewModel: VerseSelectionViewModel = ViewModelProvider.create(
        store = viewModelStore,
        factory = viewModelFactory {
            initializer {
                VerseSelectionViewModel(
                    observeVerseSelection = { selection },
                    clearVerseSelection = {
                        clearedCount += Unit
                        selection.value = null
                    },
                    selectWholeVerses = {
                        wholeVersesCount += Unit
                        selection.value = selection.value?.copy(phrase = emptyList())
                    },
                    applyHighlightColor = { refs, color ->
                        appliedHighlights += refs to color
                        isColorApplied
                    },
                    togglePhraseHighlight = { fragments, color ->
                        toggledPhrases += fragments to color
                        PhraseHighlightEdit(
                            isApplied = isColorApplied,
                            previousRangesByVerse = emptyMap(),
                        )
                    },
                    saveLastHighlightColor = { color -> savedLastColors += color },
                    addCustomHighlightColor = { color -> addedCustomColors += color },
                    toggleSavedVerses = { refs ->
                        toggledSavedRefs += refs
                        true
                    },
                    getVersesShareContent = { _, chapterNumber, verseNumbers ->
                        VersesShareContentModel(
                            text = "Verse text",
                            reference = "Gênesis $chapterNumber:${verseNumbers.toVerseNumbersLabel()}",
                            versionAbbreviation = "ARC",
                        )
                    },
                    shouldBlockAddVerseNote = { isAddVerseNoteBlocked },
                    getMaxFreeVerseNotesAmount = { MAX_FREE_VERSE_NOTES },
                    platform = Platform.Android,
                    navigator = navigator,
                    customColorCodeEditor = CustomColorCodeEditor(),
                    observeChapterAnnotations = { flowOf(annotations) },
                    observeHighlightPalette = { flowOf(emptyList()) },
                    observeIsProUser = { flowOf(isPro) },
                    trackEvent = { name, params ->
                        trackedEvents += name
                        trackedParams[name] = params
                    },
                )
            }
        },
    )[VerseSelectionViewModel::class]

    init {
        testScope.backgroundScope.launch { viewModel.uiAction.collect { action -> actions += action } }
        testScope.backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
    }

    companion object {
        const val MAX_FREE_VERSE_NOTES = 3
    }
}
