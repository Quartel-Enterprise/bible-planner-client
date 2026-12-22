package com.quare.bibleplanner.android.feature.read.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.layout.LocalIsWideLayout
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.read.ReadNarrowScreen
import com.quare.bibleplanner.android.feature.read.ReadWideScreen
import com.quare.bibleplanner.android.feature.read.ReaderWidthLayout
import com.quare.bibleplanner.android.feature.read.VerseTextPlacements
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

internal const val READ_SCREENSHOT = "read"
internal const val LISTENING_SCREENSHOT = "listening"
internal const val ANNOTATIONS_SCREENSHOT = "annotations"

/**
 * The native reader as the Play listing shows it: dark, in the app's colors like the app root draws it, in its wide
 * layout on the tablets. The study or the player the app shows beside a wide reader is another module's, so the
 * reader is drawn as it is with that pane closed.
 */
@Composable
internal fun ReadStoreScreenshotContent(
    state: ReadUiState,
    listening: ReadListeningUiState,
) {
    AppTheme(
        theme = Theme.DARK,
        contrastType = ContrastType.Standard,
    ) {
        ExpressiveTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                val listState = rememberLazyListState()
                val verseTextPlacements = remember(listState) { VerseTextPlacements(listState) }
                // Why: the app's own rule for a reader alone in its window, so the shot picks the layout the app would.
                ReaderWidthLayout {
                    if (LocalIsWideLayout.current) {
                        ReadWideScreen(
                            state = state,
                            listening = listening,
                            listState = listState,
                            verseTextPlacements = verseTextPlacements,
                            noteMargin = null,
                            onEvent = {},
                            onListeningEvent = {},
                        )
                    } else {
                        ReadNarrowScreen(
                            state = state,
                            listening = listening,
                            listState = listState,
                            verseTextPlacements = verseTextPlacements,
                            isPane = false,
                            // Why: only the phone gets this layout, and its shots are upright.
                            isAppearanceInMenu = true,
                            noteMarginPage = null,
                            onEvent = {},
                            onListeningEvent = {},
                        )
                    }
                }
            }
        }
    }
}
