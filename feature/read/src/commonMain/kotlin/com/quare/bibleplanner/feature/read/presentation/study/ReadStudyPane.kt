package com.quare.bibleplanner.feature.read.presentation.study

import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Why: one reader's side of the study pane: whether it is beside the text, and which chapter's study belongs in it.
internal class ReadStudyPane(
    private val scope: CoroutineScope,
    private val studyUseCases: ReadStudyUseCases,
) {
    val isReaderShown: StateFlow<Boolean>
        field = MutableStateFlow(true)

    val support: StateFlow<StudyPaneSupport>
        field = MutableStateFlow(StudyPaneSupport.UNAVAILABLE)

    val isBeside: StateFlow<Boolean> = combine(
        support,
        studyUseCases.observeStudyPaneOpen(),
        transform = StudyPaneSupport::isPaneShown,
    ).stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = false,
    )

    /*
     * Why: a pane closed and opened again over the same chapter asks for its study again, since closing it dropped it.
     * A reader under another page asks for nothing, or its study would land beside the reader on top; it asks when it is
     * back, since the pane may have come and gone meanwhile and only the reader knows the chapter it is scrolled to.
     */
    fun observeChapterToShow(visibleChapter: Flow<ChapterLocationModel?>): Flow<ChapterLocationModel> = combine(
        isBeside,
        isReaderShown,
        visibleChapter,
    ) { isBeside, isShown, chapter -> chapter.takeIf { isBeside && isShown } }
        .distinctUntilChanged()
        .filterNotNull()

    fun setSupport(support: StudyPaneSupport) {
        this.support.value = support
    }

    fun setReaderShown(isShown: Boolean) {
        isReaderShown.value = isShown
    }

    fun setOpen(isOpen: Boolean) {
        scope.launch { studyUseCases.setStudyPaneOpen(isOpen) }
    }
}
