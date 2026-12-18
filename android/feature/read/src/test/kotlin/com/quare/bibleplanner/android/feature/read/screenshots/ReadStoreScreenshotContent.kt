package com.quare.bibleplanner.android.feature.read.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.read.ReadNarrowScreen
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

internal const val READ_SCREENSHOT = "read"
internal const val LISTENING_SCREENSHOT = "listening"
internal const val ANNOTATIONS_SCREENSHOT = "annotations"

/**
 * The native reader as the Play listing shows it: dark, in the app's colors like the app root draws it,
 * and in its narrow layout on every form factor, as the shared shot was.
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
                ReadNarrowScreen(
                    state = state,
                    listening = listening,
                    listState = rememberLazyListState(),
                    isPane = false,
                    onEvent = {},
                    onListeningEvent = {},
                )
            }
        }
    }
}
