package com.quare.bibleplanner.android.feature.chapterstudy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.insets.asStable
import com.quare.bibleplanner.android.designsystem.readerpane.LocalReaderSidePane
import com.quare.bibleplanner.android.designsystem.readerpane.ReaderSidePaneTab
import com.quare.bibleplanner.android.navigation.ReaderListenPane
import com.quare.bibleplanner.android.navigation.loadReaderListenPane

private val selectorMaxWidth = 360.dp

// Why: looked up once, not again for each study entry the reader puts beside itself.
private val readerListenPane: ReaderListenPane? by lazy { loadReaderListenPane() }

/*
 * Why: the study the reader keeps beside itself shares its pane with the listening player, behind a selector the
 * reader's listening ViewModel drives. A study the person opened shows as it is, also once a widened window puts
 * it beside the reader.
 */
@Composable
internal fun ReaderSidePaneContent(
    isCompanionBesideReader: Boolean,
    study: @Composable () -> Unit,
) {
    val pane = LocalReaderSidePane.current
    val listenPane = readerListenPane
    if (!isCompanionBesideReader || listenPane == null) {
        study()
        return
    }
    // Why: turning to the other side and back keeps where each side was scrolled to.
    val sideStateHolder = rememberSaveableStateHolder()
    // Why: the reader turns the pane to the player instead of opening the player's sheet only while one is here.
    DisposableEffect(pane) {
        pane.onPaneShown()
        onDispose(pane::onPaneHidden)
    }
    if (!pane.isListeningOffered) {
        sideStateHolder.SaveableStateProvider(ReaderSidePaneTab.STUDY) { study() }
        return
    }
    val topInsets = WindowInsets.systemBars.asStable().only(WindowInsetsSides.Top)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // Why: neither side until the reader knows the remembered choice, so the study doesn't flash before the player.
        val tab = pane.tab ?: return@Column
        ReaderSidePaneTabRow(
            modifier = Modifier
                .windowInsetsPadding(topInsets)
                .align(Alignment.CenterHorizontally),
            tab = tab,
            onSelect = pane::select,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .consumeWindowInsets(topInsets),
        ) {
            sideStateHolder.SaveableStateProvider(tab) {
                if (tab == ReaderSidePaneTab.STUDY) {
                    study()
                } else {
                    Box(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars.asStable())) {
                        listenPane.Content(onListenClick = pane::listen)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderSidePaneTabRow(
    tab: ReaderSidePaneTab,
    onSelect: (ReaderSidePaneTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = ReaderSidePaneTab.entries
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .widthIn(max = selectorMaxWidth)
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp,
            ),
    ) {
        tabs.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == tab,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = tabs.size,
                ),
            ) {
                Text(
                    text = stringResource(
                        if (option == ReaderSidePaneTab.STUDY) {
                            R.string.chapter_study_pane_study
                        } else {
                            R.string.chapter_study_pane_listen
                        },
                    ),
                )
            }
        }
    }
}
