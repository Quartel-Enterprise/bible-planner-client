package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

private val pagePadding = 20.dp
private val rulerPagePadding = 32.dp

/*
 * Why: half opened like a book the hinge splits the window whatever the person chose, so with the study closed the half
 * after it is a page for the notes. Null while another pane has that half: the study, or the selected verses' panel.
 */
@Composable
internal fun rememberNoteMarginPage(
    state: NoteMarginState,
    readUiState: ReadUiState,
    readerWidth: Dp,
): NoteMarginPlacement? {
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val split = rememberFoldPaneSplit(windowWidthPx) ?: return null
    val isWholeWindow = with(LocalDensity.current) { readerWidth.roundToPx() } >= windowWidthPx
    if (LocalWindowFold.current?.isHalfOpened != true || readUiState.isChapterStudyBeside || !isWholeWindow) return null
    val textPadding = if (readUiState.settings.isRulerEnabled) rulerPagePadding else pagePadding
    val marginStart = split.startPaneWidth + split.foldWidth
    return NoteMarginPlacement(
        state = state,
        readerPaneWidth = split.startPaneWidth,
        textStart = textPadding,
        textEnd = readerWidth - split.startPaneWidth + textPadding,
        marginStart = marginStart + pagePadding,
        marginWidth = readerWidth - marginStart - pagePadding * 2,
    )
}
