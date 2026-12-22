package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.NoteMarginViewModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration.Companion.milliseconds

private val echoMaxDelay = 500.milliseconds

// Why: only while the margin shows, so a phone never reads the chapter's drawings.
@Composable
internal fun NoteMarginChaptersEffect(
    state: NoteMarginState,
    chapters: List<ReadChapterUiModel>,
) {
    LaunchedEffect(state) {
        snapshotFlow { state.canvasGroup.penUseCount }.collectLatest {
            delay(echoMaxDelay)
            state.canvasGroup.forgetEchoes()
        }
    }
    chapters.forEach { chapter ->
        key(chapter.chapter) {
            NoteMarginChapterEffect(
                state = state,
                chapter = chapter.chapter,
            )
        }
    }
}

@Composable
private fun NoteMarginChapterEffect(
    state: NoteMarginState,
    chapter: ChapterRef,
) {
    val viewModel = koinViewModel<NoteMarginViewModel>(key = "note-margin-$chapter") { parametersOf(chapter) }
    val uiState by viewModel.uiState.collectAsState()
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is NoteMarginUiAction.DiscardStrokes -> state.discardStrokes(
                chapter = chapter,
                verseNumber = uiAction.verseNumber,
            )
        }
    }
    LaunchedEffect(state, viewModel, uiState) {
        state.update(
            chapter = chapter,
            marginChapter = NoteMarginChapter(
                marginNotes = uiState.marginNotes,
                onEvent = viewModel::onEvent,
            ),
        )
    }
}
